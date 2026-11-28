package com.inzent.taskhistory.controller.page;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class SpacePageController {

    // 스페이스 목록
    @GetMapping("/spaces")
    public String list() {
        return "spaces/list";
    }

    // 스페이스에 들어가면 업무 탭부터
    @GetMapping("/spaces/{spaceId}")
    public String home(@PathVariable Long spaceId) {
        return "redirect:/spaces/" + spaceId + "/tasks";
    }

    // 스페이스 화면 한 장. 주소의 탭으로 처음 열 탭만 정한다 (탭 전환은 화면에서 새로고침 없이)
    @GetMapping("/spaces/{spaceId}/{tab:tasks|summary|epics|members}")
    public String space(@PathVariable Long spaceId, @PathVariable String tab, Model model) {
        model.addAttribute("spaceId", spaceId);
        model.addAttribute("tab", tab);
        return "spaces/space";
    }

    // 업무 등록
    @GetMapping("/spaces/{spaceId}/tasks/new")
    public String createForm(@PathVariable Long spaceId, Model model) {
        model.addAttribute("spaceId", spaceId);
        return "tasks/form";
    }

    // 내 업무 (모든 스페이스)
    @GetMapping("/my-tasks")
    public String myTasks() {
        return "my-tasks";
    }
}
