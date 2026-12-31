package com.viniciusandrade.bilheteria.comum;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * O front-end (React) é gerado em static/ e servido pela própria API.
 * As rotas dele não existem como arquivo: quem abre /login direto ou dá F5
 * recebe o index.html, e o React Router desenha a tela certa.
 */
@Controller
public class FrontendController {

    @GetMapping({ "/login", "/importacao" })
    public String telaDoFront() {
        return "forward:/index.html";
    }
}
