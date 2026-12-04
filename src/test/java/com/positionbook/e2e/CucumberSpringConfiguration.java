package com.positionbook.e2e;

import com.positionbook.service.InMemoryPositionBook;
import com.positionbook.service.PositionBook;
import io.cucumber.spring.CucumberContextConfiguration;
import io.cucumber.spring.ScenarioScope;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;


@CucumberContextConfiguration
@SpringBootTest
@AutoConfigureMockMvc
public class CucumberSpringConfiguration {

  /** Gives each scenario an empty position book. */
  @TestConfiguration
  static class EmptyBookPerScenario {

    @Bean
    @Primary
    @ScenarioScope
    PositionBook scenarioPositionBook() {
      return new InMemoryPositionBook();
    }
  }
}
