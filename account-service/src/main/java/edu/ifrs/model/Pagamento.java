package edu.ifrs.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Pagamento(Long id, Long pedidoId, BigDecimal valor, String metodo, String status, LocalDateTime dataProcessamento) {
}
