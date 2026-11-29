package school.sptech;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import school.sptech.dto.AlertaRelatorioDTO;

import java.time.LocalDateTime;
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

    public String gerarHtmlRelatorioAlertas(String empresaId, List<AlertaRelatorioDTO> alertas) {
        Context contexto = new Context();
        contexto.setVariable("empresaId", empresaId);
        contexto.setVariable("alertas", alertas);
        contexto.setVariable("totalAlertas", alertas.size());
        contexto.setVariable("dataGeracao", LocalDateTime.now());

        return templateEngine.process("relatorio-alertas", contexto);
    }
}