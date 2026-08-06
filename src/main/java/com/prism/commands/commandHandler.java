package com.prism.commands;

import com.prism.Utils.InviteRoleTracker;
import com.prism.Utils.StandardLogger;
import com.prism.VariColour;
import com.prism.config.depthsConfig;
import lombok.val;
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
                
                Commands.slash("create-ticket", "Create a support ticket.")
        ).queue();
    }
    
    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        if (event.getChannel() != depthsConfig.INSTANCE.getObservatory()) {
            LOGGER.log("Slash command received from an unknown channel: %s", event.getChannel().getName());
            event.reply("This command can only be used in the observatory channel.").setEphemeral(true).queue();
            return;
        }
        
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
        event.reply("Commands: ping, uptime, info, help, addfriendaccount, removefriendaccount, listfriendaccounts, create-ticket").queue();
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
        
        TextInput maxUseInput = TextInput.create("max_uses", "Max Uses", TextInputStyle.SHORT)
                .setPlaceholder("Enter the maximum number of uses for the invite (default: 1, over amount will default to your max")
                .setMinLength(1)
                .setMaxLength(5)
                .setRequired(false)
                .build();
        
        Modal modal = Modal.create("addfriendaccount", "Add Friend Account")
                .addActionRow(usernameInput)
                .addActionRow(maxAgeInput)
                .addActionRow(maxUseInput)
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
                handleRemoveFriendAccountModal(event);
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
        
        int initUses = event.getValue("max_uses") != null ? Integer.parseInt(event.getValue("max_uses").getAsString()) : 1; // Default max uses of 1
        long roleId = getRoleForUserInvite(event.getUser().getIdLong());
        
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
    
    private static void handleRemoveFriendAccountModal(ModalInteractionEvent event) {
        String username = event.getValue("username").getAsString();
        // Add logic to remove the friend's account using the provided username
        event.reply("Friend account '" + username + "' has been removed.").setEphemeral(true).queue();
    }
    
    private static void handleCreateTicketModal(ModalInteractionEvent event) {
        String subject = event.getValue("subject").getAsString();
        String description = event.getValue("description").getAsString();
        // Add logic to create a support ticket with the provided subject and description
        event.reply("Support ticket created successfully.").setEphemeral(true).queue();
    }
    
    private static long getRoleForUserInvite(long userId) {
        LOGGER.debug(String.format("Getting role for user ID: %d", userId));
        LOGGER.debug("------------------------------------------------------------------------");
        
        AtomicInteger val = new AtomicInteger();
        val.set(0); // Default max uses for other users
        
//        User user = (User) User.fromId(userId);
        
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