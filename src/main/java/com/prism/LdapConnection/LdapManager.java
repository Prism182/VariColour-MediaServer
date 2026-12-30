package com.prism.LdapConnection;

import com.prism.Utils.StandardLogger;
import com.prism.config.depthsConfig;
import io.github.cdimascio.dotenv.Dotenv;

import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.*;
import javax.naming.ldap.LdapName;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Hashtable;

public class LdapManager {
    static final StandardLogger LOGGER = new StandardLogger("LdapManager");
    
    static Dotenv dotenv = Dotenv.configure().load();
    static String adminPass = dotenv.get("LDAP_ADMIN_PASSWORD");
    
    private static final String LDAP_URL = "ldap://openldap:389";
    private static final String ADMIN_DN = "cn=admin,dc=ldap,dc=prism182,dc=com";
    private static final String ADMIN_PW = adminPass;
    private static final String BASE_DN = "ou=people,dc=ldap,dc=prism182,dc=com";
    // Setup connection properties
    private static Hashtable<String, String> getLdapEnv() {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, LDAP_URL);
        env.put(Context.SECURITY_AUTHENTICATION, "simple");
        env.put(Context.SECURITY_PRINCIPAL, ADMIN_DN);
        env.put(Context.SECURITY_CREDENTIALS, ADMIN_PW);
        return env;
    }
    
    /**
     * Hashes a raw password into standard OpenLDAP SSHA format.
     */
    
    private static String generateSSHA(String password) throws Exception {
        // Generate a random 4 byte salt
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[4];
        random.nextBytes(salt);
        
        // Hash password combined with salt using SHA-1
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        digest.reset();
        digest.update(password.getBytes(StandardCharsets.UTF_8));
        digest.update(salt);
        byte[] hash = digest.digest();
        
        // Combine hash and salt into a Single byte array
        byte[][] combined = new byte[][]{hash, salt};
        int length = hash.length + salt.length;
        byte[] finalBytes = new byte[length];
        System.arraycopy(hash, 0, finalBytes, 0 , hash.length);
        System.arraycopy(salt, 0 , finalBytes, hash.length, salt.length);
        
        // Encode to Base64 and prepennd the required openLDAP identity tag
        return "{SSHA}" + Base64.getEncoder().encodeToString(finalBytes);
    }
    
    /**
    *
    * Queries the database to find the highest existing uidNumber.
    * Prevents database conflicts if the bot restarts or goes offline.
    *
     */
    public static int getNextUidNumber() throws Exception {
        InitialDirContext ctx = new InitialDirContext(getLdapEnv());
        SearchControls controls = new SearchControls();
        controls.setSearchScope(SearchControls.ONELEVEL_SCOPE);
        controls.setReturningAttributes(new String[]{"uidNumber"});
        
        // Search for all posixAccounts under ou=people
        NamingEnumeration<SearchResult> results = ctx.search(BASE_DN, "(objectClass=posixAccount)", controls);
        
        int maxUidNo = 10000; // Start threshold for uidNumber if no entries exist
        while (results.hasMore()) {
            SearchResult result = results.next();
            Attribute uidAttr = result.getAttributes().get("uidNumber");
            if (uidAttr != null) {
                int currUidNo = Integer.parseInt((String) uidAttr.get());
                if (currUidNo > maxUidNo) {
                    maxUidNo = currUidNo;
                }
            }
        }
        ctx.close();
        return maxUidNo + 1; // Return the next available uidNumber
    }
    
    /**
     * Creates a new user in the LDAP directory.
     */
    
    public static void createLdapUser(String username, String password) throws Exception {
        // Get the next available uidNumber
        int nextUidNumber = getNextUidNumber();
        
        InitialDirContext ctx = new InitialDirContext(getLdapEnv());
        Attributes attrs = new BasicAttributes(true); // Case-ignore
        
        // Add structure objectClasses
        Attribute objClass = new BasicAttribute("objectClass");
        objClass.add("top");
        objClass.add("inetOrgPerson");
        objClass.add("posixAccount");
        objClass.add("shadowAccount");
        attrs.put(objClass);
        
        // Map schema attributes
        attrs.put("uid", username);
        attrs.put("cn", username);
        attrs.put("sn", "DiscordUser");
        attrs.put("userPassword", password);
        attrs.put("uidNumber", String.valueOf(nextUidNumber));
        attrs.put("gidNumber", "10001"); // Matches your standard group
        attrs.put("homeDirectory", "/home/" + username);
        attrs.put("loginShell", "/bin/bash");
        
        // bind to absolute DN target
        String userDn = "cn=" + username + "," + BASE_DN;
        ctx.createSubcontext(userDn, attrs);
        
        ctx.close();
        LOGGER.log("Successfully created LDAP user: %s with uidNumber: %d", username, nextUidNumber);
    }
    
    /**
     * Updates the password for an existing LDAP user.
     */
    
    public static void updateLdapPassword(String username, String newRawPassword) throws Exception {
        InitialDirContext ctx = new InitialDirContext(getLdapEnv());
        
        String sanitizedUsername = username.replace(".", "_").split("#")[0]; // Remove any suffix after '#'
        
        // Identify the exact user path
        String userDn = "uid=" + sanitizedUsername + "," + BASE_DN;
        
        try {
            // Hash the new ppassword into SSHA format
            String newHashedPassword = generateSSHA(newRawPassword);
            
            // Create a modification item.
            // Replacing the old password with the new one.
            ModificationItem[] mods = new ModificationItem[1];
            Attribute modPassword = new BasicAttribute("userPassword", newHashedPassword);
            
            mods[0] = new ModificationItem(DirContext.REPLACE_ATTRIBUTE, modPassword);
            
            // Push change to LDAP server
            ctx.modifyAttributes(userDn, mods);
            LOGGER.log("Successfully updated password in LDAP for user: " + sanitizedUsername);
            
        } catch (javax.naming.NameNotFoundException e) {
            LOGGER.error("Error: Cannot change password. User " + sanitizedUsername + " does not exist.");
            throw e;
        } finally {
            ctx.close();
        }
    }
    
    /**
     * Deletes a user from the LDAP directory.
     */
    
    public static void deleteLdapUser(String username) throws Exception {
        InitialDirContext ctx = new InitialDirContext(getLdapEnv());
        
        
        String sanitizedUsername = username.replace(".", "_").split("#")[0]; // Remove any suffix after '#'
        
        // Construct the absolute string pointing to the user
        LdapName userDn = new LdapName("cn=" + sanitizedUsername + "," + BASE_DN);
        
        try {
            // Delete the user object directly
            ctx.destroySubcontext(userDn);
            LOGGER.log("Successfully removed LDAP user context: " + sanitizedUsername);
        } catch (javax.naming.NameNotFoundException e) {
            LOGGER.error("Error: User " + sanitizedUsername + " did not exist in the database.");
            throw e;
        } finally {
            ctx.close();
        }
    }
}
