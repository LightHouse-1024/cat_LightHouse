package light.house.basic;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * IOT项目启动类
 * 排除默认数据源自动配置，由dynamic-datasource接管
 */
@SpringBootApplication
@MapperScan(basePackages = {"light.house.basic.dao.mapper"})
@EnableScheduling
public class BasicMain implements ApplicationListener<WebServerInitializedEvent> {

    // 存储服务端口
    private static int serverPort;

    public static void main(String[] args) {
        // 启动Spring容器
        WebServerApplicationContext context = (WebServerApplicationContext) SpringApplication.run(BasicMain.class, args);
        checkEnv(context.getEnvironment());
    }

    /**
     * 监听Web服务器初始化事件，获取端口号
     */
    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        serverPort = event.getWebServer().getPort();
    }


    private static void checkEnv(Environment env) {
        try {
            // 获取本机 IP 地址（优先取内网 IP）
            InetAddress localAddress = InetAddress.getLocalHost();
            String ip = localAddress.getHostAddress();

            // 构建基础访问地址
            String baseUrl = "http://" + ip + ":" + serverPort;
            String swaggerUrl = baseUrl + "/swagger-ui.html";

            // 打印服务信息
            System.out.println("========================================");
            System.out.println("✅ 服务启动成功！");
            System.out.println("🔌 服务 IP 地址：" + ip);
            System.out.println("📝 服务端口号：" + serverPort);
            System.out.println("🌐 访问地址：" + baseUrl);
            System.out.println(checkEnable("springdoc.api-docs.enabled", env) ? "📚 Swagger UI  :" + swaggerUrl : "📚 Swagger UI  : 未开启");
            System.out.println("========================================");
        } catch (UnknownHostException e) {
            System.err.println("获取服务器 IP 失败：" + e.getMessage());
            String localhostUrl = "http://localhost:" + serverPort;
            String swaggerUrl = localhostUrl + "/swagger-ui.html";
            // 兜底打印端口
            System.out.println("========================================");
            System.out.println("✅ 服务启动成功！");
            System.out.println("📝 服务端口号：" + serverPort);
            System.out.println("🌐 访问地址：" + localhostUrl);
            System.out.println("📚 Swagger UI  :" + swaggerUrl);
            System.out.println("========================================");
        }
    }

    private static boolean checkEnable( String key, Environment env) {
        String val = env.getProperty(key);
        return val != null && val.equalsIgnoreCase("true");
    }
}