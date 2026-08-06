package com.prism.Utils;

import com.prism.SQLite.DatabaseHandler;
import com.prism.SQLite.FieldType;
import com.prism.SQLite.Table;
import net.dv8tion.jda.api.entities.Invite;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

public class InviteRoleTracker extends ListenerAdapter {
    protected final StandardLogger LOGGER = new StandardLogger("InviteRoleTracker");
    private final DatabaseHandler databaseHandler = new DatabaseHandler();
    
////    private final Map<String, Integer> inviteMaxUsesCache = new ConcurrentHashMap<>();
    
    //Maps: Invite code -> Use count
    private static final Map<String, Integer> inviteUsesCache = new ConcurrentHashMap<>();
    
    // Maps: Invite Code -> Connected Role ID
    private static final Map<String, Long> inviteRoleConnections = new ConcurrentHashMap<>();
    
    // Maps: Invite Code -> Inviting User
          private static final Map<User, String> invitingUserInvite = new ConcurrentHashMap<>();
    
    /**
     * Call this method whenever your bot generates an invite meant to connect a role.
     */
    public void registerConnectedInvite(User invitingUser, String code, int initialUses, long roleId) {
        String trimmedCode = code.trim();
        LOGGER.log("Registering connected invite: Code=%s, InitialUses=%d, RoleID=%d", trimmedCode, initialUses, roleId);
//        inviteMaxUsesCache.put(code, initialUses);
        inviteUsesCache.put(trimmedCode, 0);
        inviteRoleConnections.put(trimmedCode, roleId);
        invitingUserInvite.put(invitingUser, trimmedCode);
    }
    
    @Override
    public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
        // Retrieve live server invites from Discord
        event.getGuild().retrieveInvites().queue(liveInvites -> {
            String usedCode = null;
            
            for (Invite liveInvite : liveInvites) {
                String code = liveInvite.getCode().trim();
                int liveUses = liveInvite.getUses();
                
                LOGGER.log("Checking invite code: \"%s\", code is contained=%s, LiveUses=%d", code, inviteUsesCache.containsKey(code), liveUses);
                
                
                // Check if this invite code is being tracked by the system
                if (inviteUsesCache.containsKey(code)) {
                    int cachedUses = inviteUsesCache.get(code);
                    // If the use count went up, this is the link they used
                    if (liveUses > cachedUses) {
                        usedCode = code;
                        inviteUsesCache.put(code, liveUses); // Update the cache
                        break;
                    }
                }
            }
            
            LOGGER.log("Member %s joined using invite code: %s", event.getUser().getAsTag(), usedCode);
            
            // Assign the role if a tracked invite link matches
            if (usedCode != null && inviteRoleConnections.containsKey(usedCode)) {
                long roleId = inviteRoleConnections.get(usedCode);
                Role connectedRole = event.getGuild().getRoleById(roleId);
                
                if (connectedRole != null) {
                    event.getGuild().addRoleToMember(event.getMember(), connectedRole)
                            .reason("Joined via connected role invite link: " + usedCode)
                            .queue();
                    
                }
            }
            prepareDatabase();
            for (Map.Entry<User, String> entry : invitingUserInvite.entrySet()) {
                User inviter = entry.getKey();
                String code = entry.getValue();
                if (code.equals(usedCode)) {
                    indexUserFriend(inviter, event.getUser());
                    break;
                }
            }
        });
    }
    
    
    private void prepareDatabase() {
        createMessageIndexTable();
    }
    
    private void createMessageIndexTable() {
        Table.Builder tableBuilder = new Table.Builder("UserInvitedFriendList");
        tableBuilder.addField("id", FieldType.LONG, true, true);
        tableBuilder.addField("Inviter", FieldType.STRING, false, true);
        tableBuilder.addField("InviterID", FieldType.LONG, false, true);
        tableBuilder.addField("Friend", FieldType.LONG, false, true);
        tableBuilder.addField("FriendID", FieldType.LONG, false, true);
        tableBuilder.addField("timeStampOfFriendJoin", FieldType.TIME, false, true);
        Table table = tableBuilder.build();
        databaseHandler.createNewTable(table);
    }
    
    public void indexUserFriend(User inviter, User friend) {
        Random random = new Random();
        long id = getNextUniqueId();
        long userId = inviter.getIdLong();        long friendId = friend.getIdLong();
        LocalDateTime timestamp = LocalDateTime.now();
        String sql = String.format("INSERT INTO UserInvitedFriendList (id, inviter, inviterID, friend, friendID, timeStampOfFriendJoin) VALUES (%d, '%s', %d, '%s', %d, '%s')", id, inviter.getAsTag(), userId, friend.getAsTag(), friendId, timestamp.toString());
        databaseHandler.executeSQL(sql);
    }
    
    public long getNextUniqueId() {
        String sql = "SELECT MAX(id) AS max_id FROM UserInvitedFriendList";
        List<Map<String, Object>> result = databaseHandler.executeQuerySQL(sql);
        
          if (result.isEmpty() || result.get(0).get("max_id") == null) {
              return 1; // Start from 1 if the table is empty
          } else {
              return ((Number) result.get(0).get("max_id")).longValue() + 1;
          }
    }
    
}
