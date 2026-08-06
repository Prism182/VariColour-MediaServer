package com.prism.config;

import com.prism.Utils.StandardLogger;
import io.github.cdimascio.dotenv.Dotenv;
import lombok.Getter;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;

import java.util.List;

public class depthsConfig {
    static final StandardLogger LOGGER = new StandardLogger("Configs");
    public static final depthsConfig INSTANCE = new depthsConfig();
    
    Dotenv dotenv = Dotenv.configure().load();
    String token = dotenv.get("DISCORD_BOT_TOKEN");
    @Getter
    String webhook = dotenv.get("WEBHOOK_URL");
    
    
    private JDA jda;
    
    @Getter
    private String accessToken;
    
    @Getter
    private Guild guild;
    @Getter
    private TextChannel observatory;
    @Getter
    private TextChannel botTesting;
    
    @Getter
    private Category ticketsCategory;
    
    private String webhookUrl;
    
    @Getter
    private Role teir4Role;
    @Getter
    private Role teir3Role;
    @Getter
    private Role teir2Role;
    @Getter
    private Role teir1Role;
    
    @Getter
    private User prism;
    
    @Getter
    private List<Member> members;
    
    public void load(JDA jda) {
        this.jda = jda;
        
        this.accessToken = token;
        
        this.guild = jda.getGuildById(1532816072238174399L);
        if (this.guild == null) {
            LOGGER.error("The studio seems to not be on my radar. Am I not there yet?");
            System.exit(2);
        }
        
        this.observatory = guild.getTextChannelById("1532817135527657604");
        this.botTesting = guild.getTextChannelById("1534897126545297539");
        
        this.ticketsCategory = guild.getCategoryById("1532819460031909928");
        
        this.members = this.guild.getMembers();
        
        
        this.teir4Role = guild.getRoleById("1532818639349092563");
        this.teir3Role = guild.getRoleById("1532818548492337182");
        this.teir2Role = guild.getRoleById("1532818126947745883");
        this.teir1Role = guild.getRoleById("1532818056059814199");
        
        this.webhook = webhookUrl;
        
        this.prism = jda.retrieveUserById("741670077128245300").complete();
    }
    
    public JDA getJDA() {
        return this.jda;
    }
    
}
