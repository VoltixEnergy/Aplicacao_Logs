package school.sptech;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import school.sptech.dto.AlertaRelatorioDTO;
import school.sptech.dto.ComponenteResumoDTO;
import school.sptech.dto.MesResumoDTO;
import school.sptech.dto.ServidorCriticoDTO;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class GeradorHtml {

    private final TemplateEngine templateEngine;

    public GeradorHtml() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        templateEngine = new TemplateEngine();
        templateEngine.setTemplateResolver(resolver);
    }

    public String gerarHtmlRelatorioExecutivo(
            String nomeEmpresa,
            int totalMesAtual,
            int metaMesAnterior,
            List<ComponenteResumoDTO> porComponente,
            List<MesResumoDTO> ultimos4Meses,
            List<ServidorCriticoDTO> servidoresCriticos,
            List<AlertaRelatorioDTO> alertasCiclo
    ) {
        Context contexto = new Context();
        contexto.setVariable("nomeEmpresa", nomeEmpresa);
        contexto.setVariable("totalMesAtual", totalMesAtual);
        contexto.setVariable("metaMesAnterior", metaMesAnterior);
        contexto.setVariable("metaUltrapassada", totalMesAtual > metaMesAnterior);
        contexto.setVariable("porComponente", porComponente);
        contexto.setVariable("ultimos4Meses", ultimos4Meses);
        contexto.setVariable("servidoresCriticos", servidoresCriticos);
        contexto.setVariable("alertasCiclo", alertasCiclo);
        contexto.setVariable("dataGeracao", LocalDateTime.now());

        return templateEngine.process("relatorio-alertas", contexto);
    }

    // Sobrecarga de compatibilidade caso alguma outra classe chame o método antigo
    public String gerarHtmlRelatorioAlertas(String empresaId, List<AlertaRelatorioDTO> alertas) {
        return gerarHtmlRelatorioExecutivo(
                empresaId,
                alertas.size(),
                0,
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                alertas
        );
    }
}