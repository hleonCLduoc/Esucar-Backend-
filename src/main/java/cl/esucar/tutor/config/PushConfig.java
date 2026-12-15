package cl.esucar.tutor.config;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.Executor;
@Configuration @EnableAsync
public class PushConfig {
    @Bean(name="pushExecutor") public Executor pushExecutor() {
        var e=new ThreadPoolTaskExecutor();e.setCorePoolSize(1);e.setMaxPoolSize(2);e.setQueueCapacity(100);
        e.setThreadNamePrefix("esucar-push-");e.initialize();return e;
    }
}
