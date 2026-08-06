package com.prism;

import com.prism.SQLite.DatabaseHandler;
import com.prism.Utils.StandardLogger;
import com.prism.commands.commandHandler;
import com.prism.config.depthsConfig;
import lombok.Getter;
import lombok.SneakyThrows;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;

import java.io.Console;

public class VariColour extends ListenerAdapter {
    protected static final StandardLogger LOGGER = new StandardLogger("VariColour");
    public static final VariColour INSTANCE = new VariColour();
    
    static {
        INSTANCE.awake();
    }
    
    @Getter
    private final long startupTime;
    
    @Getter
    private final Guild guild;
    
    @SneakyThrows
    private VariColour() {
        this.startupTime = System.currentTimeMillis();
        
        this.guild = depthsConfig.INSTANCE.getGuild();
        LOGGER.log("Guild is %s", guild);
        if (this.guild == null) {
            LOGGER.error("Vari's Runtime could not be located. Is the machine not there yet?");
            System.exit(2);
            throw new IllegalStateException();
        }
        
        depthsConfig.INSTANCE.getJDA().addEventListener(this);
    }
    
    private void awake(){
        commandHandler.INSTANCE.init();
        
        LOGGER.log("Runtime Channels: %s", this.guild.getChannels().size());
        LOGGER.log("Runtime Roles: %s", this.guild.getRoles().size());
        LOGGER.log("Memberlist size: " + this.guild.getMembers().size());
        for (Member member : this.guild.getMembers()) {
            LOGGER.debug("Received Member: " + member.getUser().getAsTag());
        }
        checkForNewVersion();
        initDatabase();
    }
    
    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        LOGGER.log("Message received: %s", event.getMessage().getContentRaw());
        if (event.isFromGuild() && event.getGuild() == this.guild) {
            if (event.getAuthor().isBot() || event.getAuthor().isSystem()) return;
//            event.getMessage().addReaction(depthsConfig.INSTANCE.getVariEmoji()).queue();
//            event.getMessage().removeReaction(depthsConfig.INSTANCE.getVariEmoji()).queueAfter(1, TimeUnit.SECONDS);
        }
    }
    
    public void shutdown() {
        LOGGER.log("VariColour Instance is shutting down...");
        System.exit(0);
    }
    
    public static void checkForNewVersion() {
        String currentVersion = "1.0.0"; // Replace with your current version
        String latestVersion = fetchLatestVersionFromServer(); // Implement this method to fetch the latest version from your server
        
        if (!currentVersion.equals(latestVersion)) {
            LOGGER.log("A new version of VariColour is available: %s (current: %s)", latestVersion, currentVersion);
            // You can add additional logic here, such as notifying users or prompting for an update
            depthsConfig.INSTANCE.getBotTesting().sendMessage(String.format("A new version of VariColour is available: %s (current: %s)", latestVersion, currentVersion)).queue();
        } else {
            LOGGER.log("VariColour is up to date (version: %s)", currentVersion);
            depthsConfig.INSTANCE.getBotTesting().sendMessage(String.format("VariColour is up to date (version: %s)", currentVersion)).queue();
        }
    }
    
    private static String fetchLatestVersionFromServer() {
          return "1.0.0"; // Replace with actual logic to fetch the latest version
    }
    
    private void initDatabase() {
        LOGGER.log("Initializing database...");
        new DatabaseHandler();
    }
}
