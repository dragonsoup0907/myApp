package com.inzent.taskhistory.controller.page;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/tasks")
public class TaskPageController {

    @GetMapping("/{taskId}")
    public String detail(@PathVariable Long taskId, Model model) {
        model.addAttribute("taskId", taskId);
        return "tasks/detail";
    }

    // 하위 작업 상세
    @GetMapping("/{taskId}/subtasks/{subtaskId}")
    public String subtaskDetail(@PathVariable Long taskId, @PathVariable Long subtaskId, Model model) {
        model.addAttribute("taskId", taskId);
        model.addAttribute("subtaskId", subtaskId);
        return "tasks/subtask";
    }

    @GetMapping("/{taskId}/edit")
    public String editForm(@PathVariable Long taskId, Model model) {
        model.addAttribute("taskId", taskId);
        return "tasks/form";
    }
}
