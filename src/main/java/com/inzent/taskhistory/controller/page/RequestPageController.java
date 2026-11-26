package com.inzent.taskhistory.controller.page;

import com.inzent.taskhistory.common.AdminOnly;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

// 관리자 화면 (관리자가 아니면 403 에러 화면)
@AdminOnly
@Controller
@RequestMapping("/admin")
public class RequestPageController {

    @GetMapping("/requests")
    public String requests() {
        return "admin/requests";
    }

    @GetMapping("/requests/{requestId}")
    public String requestDetail(@PathVariable Long requestId, Model model) {
        model.addAttribute("requestId", requestId);
        return "admin/request-detail";
    }

    @GetMapping("/unlock")
    public String unlock() {
        return "admin/unlock";
    }
}