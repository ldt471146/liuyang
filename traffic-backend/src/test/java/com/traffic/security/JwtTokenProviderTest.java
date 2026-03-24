package com.traffic.security; 
 
import org.junit.jupiter.api.Test; 
import org.springframework.boot.test.context.runner.ApplicationContextRunner; 
 
import static org.assertj.core.api.Assertions.assertThat; 
 
class JwtTokenProviderTest { 
 
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner() 
            .withUserConfiguration(JwtTokenProvider.class); 
 
    @Test 
    void createsBeanWithoutExternalJwtProperties() { 
        contextRunner.run(context -> { 
            assertThat(context).hasNotFailed(); 
            assertThat(context).hasSingleBean(JwtTokenProvider.class); 
        }); 
    } 
}
