package com.example.demo.controller;

import com.example.demo.document_and_entity.*;
import com.example.demo.service.AdminService;
import com.example.demo.service.BookmarkService;
import com.example.demo.service.CaseService;
import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

//@Controller
//@RequestMapping("/cases")
@RestController
@RequestMapping("/api")
public class CaseController {

    private final CaseService caseService;
    private final UserService userService;
    private final AdminService adminService;
    private final BookmarkService bookmarkService;

    public CaseController(CaseService caseService, BookmarkService bookmarkService,
                          UserService userService, AdminService adminService) {
        this.caseService = caseService;
        this.adminService = adminService;
        this.userService = userService;
        this.bookmarkService = bookmarkService;
    }

    // 오진사례 페이지 구성
    @GetMapping("/cases")
    public String showCases(Model model) {




        model.addAttribute("cases", caseService.getAllCases());
        return "cases";
    }

    //사례 업데이트
    @PostMapping("/update_cases")
    public String updateCases() {




        caseService.updateCasesFromApi();
        return "redirect:/cases";
    }

    @GetMapping("/update_cases")
    public String updatePage() {
        return "cases/update_form";
    }






    // 유저가 원하는 사례를 저장목록에 저장할 수 있게 함
    //@PostMapping("/bookmark")
    //public String bookMark(@RequestParam String caseId, HttpSession session) {
       // User user = userService.checkUser(session);

       // bookmarkService.addBookmark(user.getId(), caseId);
       // return "redirect:/cases/cases";
   // }
}
