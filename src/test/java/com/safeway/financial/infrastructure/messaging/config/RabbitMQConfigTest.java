package com.safeway.financial.infrastructure.messaging.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitMQConfigTest {

    private RabbitMQConfig config;

    @BeforeEach
    void setUp() {
        RabbitMQProperties properties = new RabbitMQProperties();
        properties.getExchanges().setAluno("aluno.exchange");
        properties.getQueues().setAlunoCriado("financeiro.aluno.criado.queue");
        properties.getQueues().setAlunoAtualizado("financeiro.aluno.atualizado.queue");
        properties.getQueues().setAlunoInativado("financeiro.aluno.inativado.queue");
        properties.getRoutingKeys().setAlunoCriado("aluno.criado");
        properties.getRoutingKeys().setAlunoAtualizado("aluno.atualizado");
        properties.getRoutingKeys().setAlunoInativado("aluno.inativado");

        config = new RabbitMQConfig(properties);
    }

    @Test
    @DisplayName("Todas as filas principais devem apontar para DLX e possuir DLQs e bindings correspondentes")
    void deveDeclararTodasAsDlqsEBindings() {
        Queue criadoQueue = config.alunoCriadoQueue();
        Queue atualizadoQueue = config.alunoAtualizadoQueue();
        Queue inativadoQueue = config.alunoInativadoQueue();

        assertThat(criadoQueue.getArguments())
                .containsEntry("x-dead-letter-exchange", "aluno.exchange.dlx")
                .containsEntry("x-dead-letter-routing-key", "aluno.criado.dlq");
        assertThat(atualizadoQueue.getArguments())
                .containsEntry("x-dead-letter-exchange", "aluno.exchange.dlx")
                .containsEntry("x-dead-letter-routing-key", "aluno.atualizado.dlq");
        assertThat(inativadoQueue.getArguments())
                .containsEntry("x-dead-letter-exchange", "aluno.exchange.dlx")
                .containsEntry("x-dead-letter-routing-key", "aluno.inativado.dlq");

        assertThat(config.alunoCriadoDLQ().getName()).isEqualTo("financeiro.aluno.criado.queue.dlq");
        assertThat(config.alunoAtualizadoDLQ().getName()).isEqualTo("financeiro.aluno.atualizado.queue.dlq");
        assertThat(config.alunoInativadoDLQ().getName()).isEqualTo("financeiro.aluno.inativado.queue.dlq");

        Binding criadoDlqBinding = config.alunoCriadoDLQBinding();
        Binding atualizadoDlqBinding = config.alunoAtualizadoDLQBinding();
        Binding inativadoDlqBinding = config.alunoInativadoDLQBinding();

        assertThat(criadoDlqBinding.getExchange()).isEqualTo("aluno.exchange.dlx");
        assertThat(criadoDlqBinding.getRoutingKey()).isEqualTo("aluno.criado.dlq");
        assertThat(criadoDlqBinding.getDestination()).isEqualTo("financeiro.aluno.criado.queue.dlq");

        assertThat(atualizadoDlqBinding.getExchange()).isEqualTo("aluno.exchange.dlx");
        assertThat(atualizadoDlqBinding.getRoutingKey()).isEqualTo("aluno.atualizado.dlq");
        assertThat(atualizadoDlqBinding.getDestination()).isEqualTo("financeiro.aluno.atualizado.queue.dlq");

        assertThat(inativadoDlqBinding.getExchange()).isEqualTo("aluno.exchange.dlx");
        assertThat(inativadoDlqBinding.getRoutingKey()).isEqualTo("aluno.inativado.dlq");
        assertThat(inativadoDlqBinding.getDestination()).isEqualTo("financeiro.aluno.inativado.queue.dlq");
    }
}
