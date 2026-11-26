package com.inzent.taskhistory.controller.page;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/tasks")
public class TaskPageController {

    @GetMapping
    public String list() {
        return "tasks/list";
    }

    @GetMapping("/new")
    public String createForm() {
        return "tasks/form";
    }

    @GetMapping("/{taskId}")
    public String detail(@PathVariable Long taskId, Model model) {
        model.addAttribute("taskId", taskId);
        return "tasks/detail";
    }

    @GetMapping("/{taskId}/edit")
    public String editForm(@PathVariable Long taskId, Model model) {
        model.addAttribute("taskId", taskId);
        return "tasks/form";
    }
}