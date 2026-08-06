package com.prism.Listeners;

import com.prism.LdapConnection.LdapManager;
import com.prism.Utils.StandardLogger;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public class listenerHandler extends ListenerAdapter {
    protected static final StandardLogger LOGGER = new StandardLogger("ListenerHandler");
    @Override
    public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
        CompletableFuture.runAsync(() -> {
            String username = event.getUser().getName();
            LOGGER.log("Member joined: %s", username);
            String sanitizedUsername = username.replace(".", "_");
            
            String randomPassword = generateRandomPassword(12);
            LOGGER.log("Generated password for %s: %s", sanitizedUsername, randomPassword);
            
            try {
                LdapManager.createLdapUser(sanitizedUsername, randomPassword);
                
                SendUserCredentialsToDm(event.getUser(), sanitizedUsername, randomPassword);
            } catch (Exception e) {
                LOGGER.error("Failed to create LDAP user for %s: %s", sanitizedUsername, e.getMessage());
            }
        });
    }
    
    private String generateRandomPassword(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()_+";
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < length; i++) {
            int index = (int) (Math.random() * chars.length());
            password.append(chars.charAt(index));
        }
        return password.toString();
    }
    
    private void SendUserCredentialsToDm(User user, String username, String password) {
        String message = String.format("Welcome to the media stream! The credentials for your account are shown below.\nUsername: %s\nPassword: %s\nI hope you enjoy!\nTo start watching go here:%s", username, password, "https://streaming.prism182.com");
        
        user.openPrivateChannel().queue(
                privateChannel -> {
                    privateChannel.sendMessage(message).queue(
                            success -> LOGGER.log("Sent credentials to %s", user.getAsTag()),
                            error -> LOGGER.error("Failed to send credentials to %s: %s", user.getAsTag(), error.getMessage())
                    );
                }
        );
    }
}
