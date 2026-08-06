package com.prism.Utils;

import net.dv8tion.jda.api.entities.Invite;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InviteRoleTracker extends ListenerAdapter {
    protected final StandardLogger LOGGER = new StandardLogger("InviteRoleTracker");
    
//    //Maps: Invite code -> Use count
//    private final Map<String, Integer> inviteMaxUsesCache = new ConcurrentHashMap<>();
    
    private static final Map<String, Integer> inviteUsesCache = new ConcurrentHashMap<>();
    
    // Maps: Invite Code -> Connected Role ID
    private static final Map<String, Long> inviteRoleConnections = new ConcurrentHashMap<>();
    /**
     * Call this method whenever your bot generates an invite meant to connect a role.
     */
    public void registerConnectedInvite(String code, int initialUses, long roleId) {
        String trimmedCode = code.trim();
        LOGGER.log("Registering connected invite: Code=%s, InitialUses=%d, RoleID=%d", trimmedCode, initialUses, roleId);
//        inviteMaxUsesCache.put(code, initialUses);
        inviteUsesCache.put(trimmedCode, 0);
        inviteRoleConnections.put(trimmedCode, roleId);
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
        });
    }
}
