package cl.mayor.artifact.pos.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class MesasCamareroController {
    @GetMapping("/camarero/mesas")
    @ResponseBody
    public String mesas() { return " Grid de mesas (en construcción)"; }
}