package ru.practicum.ewm.main;

import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import ru.practicum.ewm.main.api.ApiTime;
import ru.practicum.ewm.stats.client.StatsClient;

@SpringBootApplication
public class MainServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MainServiceApplication.class, args);
    }

    @Bean
    StatsClient statsClient(@Value("${stats-server.url}") String url) {
        return new StatsClient(url);
    }

    @Bean
    Jackson2ObjectMapperBuilderCustomizer apiDateTimeFormat() {
        return builder -> builder
                .serializers(new LocalDateTimeSerializer(ApiTime.FORMATTER))
                .deserializers(new LocalDateTimeDeserializer(ApiTime.FORMATTER));
    }
}
