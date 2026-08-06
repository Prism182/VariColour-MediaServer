package com.prism.commands;

import com.prism.LdapConnection.LdapManager;
import com.prism.Utils.InviteRoleTracker;
import com.prism.Utils.StandardLogger;
import com.prism.VariColour;
import com.prism.config.depthsConfig;
import lombok.val;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.UserSnowflake;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import net.dv8tion.jda.api.interactions.modals.Modal;
import net.dv8tion.jda.api.utils.data.DataObject;
import net.dv8tion.jda.internal.entities.EntityBuilder;

import java.util.Objects;
import java.util.Random;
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
                
                Commands.slash("addfriendaccount", "Add a friend's account to the media server.")
                        .setDefaultPermissions(DefaultMemberPermissions.DISABLED),
                
                Commands.slash("removefriendaccount", "Remove a friend's account from the media server.")
                        .setDefaultPermissions(DefaultMemberPermissions.DISABLED),
                
                Commands.slash("listfriendaccounts", "List all friend accounts on the media server.")
                        .setDefaultPermissions(DefaultMemberPermissions.DISABLED),
                
                Commands.slash("updatePassword", "Update your password for the media server.")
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
            case "addfriendaccount": {
                addfriendaccount(event);
                break;
            }
            case "removefriendaccount": {
                removefriendaccount(event);
                break;
            }
            case "listfriendaccounts": {
                listfriendaccounts(event);
                break;
            }
            case "updatePassword": {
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
        TextInput usernameInput = TextInput.create("username", "Username", TextInputStyle.SHORT)
                .setPlaceholder("Enter the friend's username")
                .setMinLength(1)
                .setMaxLength(32)
                .setRequired(true)
                .build();
        
        TextInput maxAgeInput = TextInput.create("max_age", "Max Age", TextInputStyle.SHORT)
                .setPlaceholder("Enter the maximum age of the invite in seconds (default: 3600)")
                .setMinLength(1)
                .setMaxLength(10)
                .setRequired(false)
                .build();
        
//        TextInput maxUseInput = TextInput.create("max_uses", "Max Uses", TextInputStyle.SHORT)
//                .setPlaceholder("Enter the maximum number of uses for the invite (default: 1, over amount will default to your max")
//                .setMinLength(1)
//                .setMaxLength(5)
//                .setRequired(false)
//                .build();
        
        Modal modal = Modal.create("addfriendaccount", "Add Friend Account")
                .addActionRow(usernameInput)
                .addActionRow(maxAgeInput)
//                .addActionRow(maxUseInput)
                .build();
        
        event.replyModal(modal).queue();
    }
    
    private static void removefriendaccount(SlashCommandInteractionEvent event) {
        TextInput usernameInput = TextInput.create("username", "Username", TextInputStyle.SHORT)
                .setPlaceholder("Enter the friend's username")
                .setMinLength(1)
                .setMaxLength(32)
                .setRequired(true)
                .build();
        
        Modal modal = Modal.create("removefriendaccount", "Remove Friend Account")
                .addActionRow(usernameInput)
                .build();
        
        event.replyModal(modal).queue();
    }
    
    private static void listfriendaccounts(SlashCommandInteractionEvent event) {
        event.reply("This command is not yet implemented.").queue();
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
            case "addfriendaccount": {
                // Handle the add friend account modal submission
                handleAddFriendAccountModal(event);
                break;
            }
            case "removefriendaccount": {
                // Handle the remove friend account modal submission
                try {
                    handleRemoveFriendAccountModal(event);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                break;
            }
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
    
    private static void handleAddFriendAccountModal(ModalInteractionEvent event) {
        String username = event.getValue("username").getAsString();
        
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
                .setMaxAge(event.getValue("max_age") != null ? Integer.parseInt(event.getValue("max_age").getAsString()) : 3600)
                .setTemporary(false)
                .setUnique(true)
                .queue(invite -> {
                    String inviteLink = invite.getUrl();
                    event.reply(String.format("Invite your friend(s) with the following link: %s", inviteLink)).setEphemeral(true).queue();
                    new InviteRoleTracker().registerConnectedInvite(invite.getCode(), finalInitUses, roleId);
                });
    }
    
    private static void handleRemoveFriendAccountModal(ModalInteractionEvent event) throws Exception {
        String username = event.getValue("username").getAsString();
        LdapManager.deleteLdapUser(username);
        Member member = event.getGuild().getMemberByTag(username);
        if (member != null) {
            Guild guild = event.getGuild();
            guild.getMember(member).kick().reason("Friend account removed by " + event.getUser().getAsTag()).queue();
            User user = member.getUser();
            user.openPrivateChannel().queue(
                    privateChannel -> {
                              privateChannel.sendMessage(String.format("Your JellyFin account has been removed by: %s\n You will no longer be able to sign in.\nTo regain access you will either need to purchase an account, or be invited again.\nTo purchase an account, you may do so here: https://buymeacoffee.com/prism182/membership\nAll levels will have access to the server.", event.getUser().getAsTag())).queue();
                    }
            );
        }
        event.reply("Friend account '" + username + "' has been removed.").setEphemeral(true).queue();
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