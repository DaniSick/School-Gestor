package dev.ledgerflow.core.config;

import dev.ledgerflow.core.report.adapter.out.pdf.PdfRenderer;
import dev.ledgerflow.core.report.application.port.out.ReportRenderer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ReportConfig {

    @Bean
    ReportRenderer reportRenderer(LedgerCoreProperties properties) {
        return new PdfRenderer(properties.timezone());
    }
}
