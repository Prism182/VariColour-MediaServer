package com.prism;

import com.prism.Listeners.listenerHandler;
import com.prism.Utils.InviteRoleTracker;
import com.prism.Utils.StandardLogger;
import com.prism.config.depthsConfig;
import io.github.cdimascio.dotenv.Dotenv;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.ChunkingFilter;
import net.dv8tion.jda.api.utils.MemberCachePolicy;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    private static final StandardLogger LOGGER = new StandardLogger("MachineBootstrap");
    public static JDA bot;
    
    static {
        LOGGER.log("Starting MachineBootstrap...");
        
        Dotenv dotenv = Dotenv.load();
        String botToken = dotenv.get("DISCORD_BOT_TOKEN");
        
        if (botToken == null || botToken.isEmpty()) {
            LOGGER.error("Bot token is missing or empty");
            System.exit(1);
        }
        
        JDABuilder builder = JDABuilder.createDefault(botToken);
        
        builder.setChunkingFilter(ChunkingFilter.ALL);
        builder.setMemberCachePolicy(MemberCachePolicy.ALL);
        
        builder.enableIntents(
                GatewayIntent.GUILD_MESSAGES,
                GatewayIntent.GUILD_MESSAGE_REACTIONS,
                GatewayIntent.GUILD_MESSAGE_TYPING,
                GatewayIntent.MESSAGE_CONTENT,
                GatewayIntent.GUILD_INVITES,
                GatewayIntent.GUILD_MEMBERS
        );
        
        builder.setStatus(OnlineStatus.ONLINE);
        builder.addEventListeners(new listenerHandler());
        builder.addEventListeners(new InviteRoleTracker());
        builder.setActivity(Activity.watching("the stars"));
        
        bot = builder.build();
        try {
            bot.awaitReady();
        } catch (InterruptedException e) {
            LOGGER.error("Bot failed to start", e);
            System.exit(1);
        }
        depthsConfig.INSTANCE.load(bot);
    }
    
    public static void main(String... args) {
        VariColour.LOGGER.log("Exiting main method...");
    }
}