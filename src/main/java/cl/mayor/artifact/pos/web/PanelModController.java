package cl.mayor.artifact.pos.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class PanelModController {
    @GetMapping("/mod/panel")
    @ResponseBody
    public String panel() { return "🛠️ Panel MOD (en construcción)"; }
}