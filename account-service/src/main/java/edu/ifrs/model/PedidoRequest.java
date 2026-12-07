package edu.ifrs.model;

import java.util.List;

public record PedidoRequest(String metodo, List<ItemRequest> itens) {
}
