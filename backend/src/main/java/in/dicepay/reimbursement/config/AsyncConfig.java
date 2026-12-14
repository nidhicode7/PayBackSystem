package in.dicepay.reimbursement.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configures a bounded {@link ThreadPoolTaskExecutor} for {@code @Async}
 * operations (e.g. email notifications), replacing Spring's default
 * unbounded {@code SimpleAsyncTaskExecutor}.
 *
 * <p>The pool is sized for I/O-bound workloads (email SMTP calls) and
 * uses a caller-runs rejection policy to apply back-pressure when the
 * queue is full.
 */
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    private static final Logger log = LoggerFactory.getLogger(AsyncConfig.class);

    /**
     * Creates a bounded thread-pool executor used by all {@code @Async}
     * annotated methods.
     *
     * @return configured executor with core=4, max=8, queue=100
     */
    @Bean(name = "asyncExecutor")
    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("async-exec-");
        executor.setRejectedExecutionHandler(
                new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        log.info("Async thread pool initialized — core={}, max={}, queue={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), 100);
        return executor;
    }

    /**
     * Handles uncaught exceptions from {@code @Async} methods by logging them.
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) ->
                log.error("Async method '{}' threw exception: {}", method.getName(), ex.getMessage(), ex);
    }
}
