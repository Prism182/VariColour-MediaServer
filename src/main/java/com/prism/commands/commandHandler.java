package com.prism.commands;

import com.prism.LdapConnection.LdapManager;
import com.prism.SQLite.DatabaseHandler;
import com.prism.Utils.InviteRoleTracker;
import com.prism.Utils.StandardLogger;
import com.prism.VariColour;
import com.prism.config.depthsConfig;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import net.dv8tion.jda.api.interactions.modals.Modal;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class commandHandler extends ListenerAdapter {
    public static final StandardLogger LOGGER = new StandardLogger("CommandHandler");
    public static final commandHandler INSTANCE = new commandHandler();
    
    private commandHandler() {
        depthsConfig.INSTANCE.getJDA().addEventListener(this);
    }
    
    public void init() {
        LOGGER.log("Registering commands...");
        this.registerCommands();
    }
    
    private void registerCommands() {
        depthsConfig.INSTANCE.getGuild().updateCommands().addCommands(
                Commands.slash("ping", "Check the bot's latency."),
                
                Commands.slash("uptime", "Check how long the bot has been running."),
                
                Commands.slash("info", "Get information about the yourself, including your subscription tier."),
                
                Commands.slash("help", "Get help with using the bot."),
                
                Commands.slash("add-friend-account", "Add a friend's account to the media server.")
                        .addOption(OptionType.INTEGER, "max_age", "The maximum age of the invite in seconds (default: 3600)", true)
                        .setDefaultPermissions(DefaultMemberPermissions.DISABLED),
                
                Commands.slash("remove-friend-account", "Remove a friend's account from the media server.")
                        .addOption(OptionType.USER, "friend", "The friend to remove", true)
                        .setDefaultPermissions(DefaultMemberPermissions.DISABLED),
                
                Commands.slash("list-friend-accounts", "List all friend accounts on the media server.")
                        .setDefaultPermissions(DefaultMemberPermissions.DISABLED),
                
                Commands.slash("update-password", "Update your password for the media server.")
                        .setDefaultPermissions(DefaultMemberPermissions.DISABLED),
                
                Commands.slash("create-ticket", "Create a support ticket.")
                
        ).queue();
    }
    
    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        switch (event.getName()) {
            case "ping": {
                ping(event);
                break;
            }
            case "uptime": {
                uptime(event);
                break;
            }
            case "info": {
                info(event);
                break;
            }
            case "help": {
                help(event);
                break;
            }
            case "add-friend-account": {
                addfriendaccount(event);
                break;
            }
            case "remove-friend-account": {
                try {
                    removefriendaccount(event);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                break;
            }
            case "list-friend-accounts": {
                listfriendaccounts(event);
                break;
            }
            case "update-password": {
                updatePassword(event);
                break;
            }
            case "create-ticket": {
                createTicket(event);
                break;
            }
        }
    }
    
    public static void ping(SlashCommandInteraction event) {
        long time = System.currentTimeMillis();
        event.reply("Pong!").setEphemeral(false).flatMap(v -> event.getHook().editOriginalFormat(
                "Pong: %d ms", System.currentTimeMillis() - time)).queue();
    }
    
    private static void uptime(SlashCommandInteractionEvent event) {
        long uptime = System.currentTimeMillis() - VariColour.INSTANCE.getStartupTime();
        
        long hrs = TimeUnit.MILLISECONDS.toHours(uptime);
        uptime -= hrs * 60L * 60L * 1000L;
        long mins = TimeUnit.MILLISECONDS.toMinutes(uptime);
        uptime -= mins * 60L * 1000L;
        long secs = TimeUnit.MILLISECONDS.toSeconds(uptime);
        
        event.reply("The machine has been awake for " + hrs + " hours, " + mins + " minutes and " + secs + " seconds.").queue();
    }
    
    private static void info(SlashCommandInteraction event) {
        event.reply("").queue();
    }
    
    private static void help(SlashCommandInteraction event) {
        event.reply(String.format("Commands:\n\"/ping\"\nThis command will ping the bot and reply with a delay,\n\n\"/uptime\"\nThis command will show you the uptime counter of the bot.,\n\n\"/info\"\nThis command will show you information about how to find the media server, and how to log on.\n\n\"/help\"\nThis command will show this message.\n\n\"/addfriendaccount\"\nRestricted to t3 subs and above.\nThis command will allow you to send and invite to your friend(s) (2 for tier 3, 6 for tier 4).\nWhen they accept they will be granted membership automatically.\nYou can later revoke this membership.\n\n\"/removefriendaccount\"\nRestricted to t3 subs and above.\nThis command allows you to revoke the membership of one of your friends who you have previously invited.\nThey will be notified of this.\n\n\"/listfriendaccounts\"\nThis command allows you to list all the friend accounts you have invited (current wip).\n\n\"create-ticket\"\nThis command can only be used in the help-channel,\n It allows you to create a ticket for moderators to help you.")).setEphemeral(true).queue();
    }
    
    private static void addfriendaccount(SlashCommandInteractionEvent event) {
        int initUses = 0; // Default max uses of 0
        long roleId = getRoleForUserInvite(event.getUser().getIdLong());
        
        if (roleId == 1532818126947745883L) { // T4 sub
            initUses = 6; // Limit to 6 use for T4 subs
            LOGGER.log("User %s is a T4 sub, setting initial uses to %d", event.getUser().getAsTag(), initUses);
        } else if (roleId == 1532818056059814199L) { // T3 sub
            initUses = 2; // Limit to 2 uses for T3 subs
            LOGGER.log("User %s is a T3 sub, setting initial uses to %d", event.getUser().getAsTag(), initUses);
        }
        
        int finalInitUses = initUses;
        event.getGuild().getDefaultChannel().asTextChannel().createInvite()
                .setMaxUses(initUses)
                .setMaxAge(event.getOption("max_age") != null ? Objects.requireNonNull(event.getOption("max_age")).getAsInt() : 3600) // Default to 1 hour if not specified
                .setTemporary(false)
                .setUnique(true)
                .queue(invite -> {
                    String inviteLink = invite.getUrl();
                    event.reply(String.format("Invite your friend(s) with the following link: %s", inviteLink)).setEphemeral(true).queue();
                    new InviteRoleTracker().registerConnectedInvite(event.getUser(), invite.getCode(), finalInitUses, roleId);
                });
    }
    
    private static void removefriendaccount(SlashCommandInteractionEvent event) throws Exception {
        String friendUsername = Objects.requireNonNull(event.getOption("friend")).getAsUser().getAsTag();
        LOGGER.debug("Friend username: %s", friendUsername);
        
        Member member = Objects.requireNonNull(Objects.requireNonNull(event.getGuild()).getMemberByTag(friendUsername.trim()));
        LOGGER.debug("Member found: %s", member);
        
        Long id = member.getIdLong();
        LOGGER.debug("Member ID: %d", id);
        
        // Gets if the user CAN remove the friend account.
        String sql = "SELECT * FROM UserInvitedFriendList WHERE InviterID = " + event.getUser().getIdLong() + " AND FriendID = '" + id + "'";
        
        if (!DatabaseHandler.INSTANCE.executeQuerySQL(sql).isEmpty()) {
            LOGGER.log("User %s is removing friend account: %s", event.getUser().getAsTag(), friendUsername);
//            LdapManager.deleteLdapUser(friendUsername);
            member = event.getGuild().getMemberByTag(friendUsername);
            if (member != null) {
                Guild guild = event.getGuild();
                User user = member.getUser();
                user.openPrivateChannel().queue(
                        privateChannel -> {
                            privateChannel.sendMessage(String.format("Your JellyFin account has been removed by: %s\n You will no longer be able to sign in.\nTo regain access you will either need to purchase an account, or be invited again.\nTo purchase an account, you may do so here: https://buymeacoffee.com/prism182/membership\nAll levels will have access to the server.", event.getUser().getAsTag())).queue();
                        }
                );
                guild.getMember(member).kick().reason("Friend account removed by " + event.getUser().getAsTag()).queueAfter(1, TimeUnit.SECONDS);
            }
            event.reply("Friend account '" + friendUsername + "' has been removed.").setEphemeral(true).queue();
        }
        else {
            event.reply("You do not have permission to remove this friend account.").setEphemeral(true).queue();
        }
    }
    
    private static void listfriendaccounts(SlashCommandInteractionEvent event) {
        String sql = "SELECT * FROM UserInvitedFriendList WHERE InviterID = " + event.getUser().getIdLong();
        List<String> friendNames = new java.util.ArrayList<>();
        List<Map<String, Object>> results = DatabaseHandler.INSTANCE.executeQuerySQL(sql);
        for (Map<String, Object> result : results) {
            String friendName = (String) result.get("Friend");
            friendNames.add(friendName);
        }
        event.reply("Friend accounts: " + friendNames).setEphemeral(true).queue();
    }
    
    private static void updatePassword(SlashCommandInteractionEvent event) {
          TextInput passwordInput = TextInput.create("new_password", "New Password", TextInputStyle.SHORT)
                    .setPlaceholder("Enter your new password")
                    .setMinLength(6)
                    .setMaxLength(32)
                    .setRequired(true)
                    .build();
          
          Modal modal = Modal.create("update-password", "Update Password")
                    .addActionRow(passwordInput)
                    .build();
          
          event.replyModal(modal).queue();
    }
    
    private static void createTicket(SlashCommandInteractionEvent event) {
        TextInput subjectInput = TextInput.create("subject", "Subject", TextInputStyle.SHORT)
                .setPlaceholder("Enter the subject of your ticket")
                .setMinLength(1)
                .setMaxLength(100)
                .setRequired(true)
                .build();
        
        TextInput descriptionInput = TextInput.create("description", "Description", TextInputStyle.PARAGRAPH)
                .setPlaceholder("Enter a detailed description of your issue")
                .setMinLength(1)
                .setMaxLength(1000)
                .setRequired(true)
                .build();
        
        Modal modal = Modal.create("create-ticket", "Create Support Ticket")
                .addActionRow(subjectInput)
                .addActionRow(descriptionInput)
                .build();
        
        event.replyModal(modal).queue();
    }
    
    @Override
    public void onModalInteraction(ModalInteractionEvent event) {
        String modalId = event.getModalId();
        switch (modalId) {
            case "update-password": {
                // Handle the update password modal submission
                try {
                    handleUpdatePasswordModal(event);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                break;
            }
            case "create-ticket": {
                // Handle the create ticket modal submission
                handleCreateTicketModal(event);
                break;
            }
        }
    }
    
    private static void handleUpdatePasswordModal(ModalInteractionEvent event) throws Exception {
          String newPassword = event.getValue("new_password").getAsString();
          String username = event.getUser().getName();
          LdapManager.updateLdapPassword(username, newPassword);
          event.reply("Your password has been updated successfully.").setEphemeral(true).queue();
    }
    
    private static void handleCreateTicketModal(ModalInteractionEvent event) {
        String subject = event.getValue("subject").getAsString();
        String description = event.getValue("description").getAsString();
        depthsConfig.INSTANCE.getTicketsCategory().createTextChannel(subject)
                .addPermissionOverride(event.getGuild().getPublicRole(), null, null) // Deny @everyone
                .addPermissionOverride(event.getMember(), null, null) // Allow the ticket creator
                .queue(ticketChannel -> {
                    ticketChannel.sendMessage(String.format("Ticket created by %s\n\n**Description:**\n%s", event.getUser().getAsTag(), description)).queue();
                    ticketChannel.sendMessage("One member of support staff will be with you shortly.\nPlease state any relevant information you could not put/fit in the description box whilst you wait.\n\nYou will be pinged by the staff member helping you.").queue();
                });
        event.reply("Support ticket created successfully.").setEphemeral(true).queue();
    }
    
    private static long getRoleForUserInvite(long userId) {
        AtomicInteger val = new AtomicInteger();
        val.set(0); // Default max uses for other users
        
        depthsConfig.INSTANCE.getMembers().forEach(member -> {
            LOGGER.debug(String.format("Checking member: %s, UserID=%s", member.getUser().getName(), member.getUser().getIdLong()));
            if (Objects.equals(member.getUser(), User.fromId(userId))) {
                LOGGER.debug(String.format("Username=%s, roles=%s", member.getUser().getName(), member.getRoles()));
                if (member.getRoles().stream().anyMatch(role -> role == depthsConfig.INSTANCE.getTeir4Role())) {
                    val.set(1);// Max uses for "T4 sub"
                } else if (member.getRoles().stream().anyMatch(role -> role == depthsConfig.INSTANCE.getTeir3Role())) {
                    val.set(2);// Max uses for "T3 sub"
                }
            }
        });
        
        if (val.get() == 1) {
            return 1532818126947745883L; // Max uses for "T4 sub"
        }
        return 1532818056059814199L; // Default max uses for "T3 Sub" users
    }
}