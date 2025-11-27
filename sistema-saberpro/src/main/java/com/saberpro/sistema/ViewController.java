package com.saberpro.sistema;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {

    @GetMapping("/login")
    public String login() {
        return "login"; // Retorna login.html
    }
    
    // Esta es la página a la que redirige después del login exitoso
    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard"; // Necesitas crear dashboard.html
    }
    
    // Página de inicio alternativa
    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }
}