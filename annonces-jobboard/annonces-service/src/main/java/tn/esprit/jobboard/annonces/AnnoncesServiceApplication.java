package tn.esprit.jobboard.annonces;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;


@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableScheduling

public class AnnoncesServiceApplication {

    /** Exchange topic partage par tous les microservices pour les evenements metier. */
    @Bean
    TopicExchange jobboardEvents() {
        return new TopicExchange("jobboard.events");
    }

    @Bean
    Declarables filePublications(TopicExchange jobboardEvents) {
        var queue = new Queue("dossier-candidat.annonce-publiee", true);
        return new Declarables(queue,
                BindingBuilder.bind(queue).to(jobboardEvents).with("annonce.publiee"));
    }

    public static void main(String[] args) {
        SpringApplication.run(AnnoncesServiceApplication.class, args);
    }


}
