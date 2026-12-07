package edu.ifrs.model;

import java.math.BigDecimal;

public record Produto(Long id, String titulo, String artista, int ano, BigDecimal preco, int quantidadeEstoque) {
}
