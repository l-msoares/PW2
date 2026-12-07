package edu.ifrs;

import edu.ifrs.client.IPayment;
import edu.ifrs.client.IProductCatalog;
import edu.ifrs.model.Pagamento;
import edu.ifrs.model.Produto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.logging.Logger;

@ApplicationScoped
public class IntegracaoService {
    private static final Logger LOGGER = Logger.getLogger(IntegracaoService.class.getName());

    @Inject
    @RestClient
    IProductCatalog catalogService;

    @Inject
    @RestClient
    IPayment paymentService;

    @Timeout(3000)
    @Retry(maxRetries = 3, delay = 500)
    public Produto consultarProduto(Long id) {
        LOGGER.info("Consultando produto " + id);
        return catalogService.buscarPorId(id);
    }

    @Timeout(10000)
    @CircuitBreaker(requestVolumeThreshold = 4, failureRatio = 0.5, delay = 5000)
    @Fallback(fallbackMethod = "pagamentoIndisponivel")
    public Pagamento pagar(Long pedidoId, String valor, String metodo) {
        LOGGER.info("Chamando o payment-service para o pedido " + pedidoId);
        return paymentService.processar(pedidoId, valor, metodo);
    }

    public Pagamento pagamentoIndisponivel(Long pedidoId, String valor, String metodo) {
        LOGGER.warning("Pagamento indisponivel para o pedido " + pedidoId);
        return new Pagamento(null, pedidoId, new BigDecimal(valor), metodo, "INDISPONIVEL",
                LocalDateTime.now());
    }
}
