package com.example.demo.controller;

import com.example.demo.document_and_entity.*;
import com.example.demo.service.AdminService;
import com.example.demo.service.BookmarkService;
import com.example.demo.service.CaseService;
import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

//@Controller
//@RequestMapping("/cases")
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:3000",
        allowCredentials = "true")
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
//    @GetMapping("")
//    public String showCases(Model model) {
//
//
//
//
//        model.addAttribute("cases", caseService.getAllCases());
//        return "cases";
//    }

    // 사례 업데이트
    @PostMapping("/admin/cases/import")
    public ResponseEntity<?> updateCases() {
        caseService.updateCasesFromApi();
        return ResponseEntity.ok(Map.of("message", "사례 업데이트 완료"));
    }

    // 사례 가져오기
    @GetMapping
    public List<Case> getAllCases() {
        return caseService.getAllCases();
    }

    // 사례 관리 (DB -> 프론트)
    @GetMapping("/admin/cases/getCases")
    public ResponseEntity<Map<String, Object>> getAdminCases(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "20") int size) {

        Page<Case> casePage = caseService.getCasesByAdmin(page - 1, size);

        // 2. 새로운 HashMap을 생성
        Map<String, Object> response = new HashMap<>();

        // 3. 프론트엔드가 원하는 Key 이름으로 데이터와 페이지 정보를 직접 넣어줌
        response.put("cases", casePage.getContent());
        response.put("totalPages", casePage.getTotalPages());

        // 4. 완성된 Map을 반환
        return ResponseEntity.ok(response);
    }

    // 검색창 사례 관리 (DB -> 프론트)




    // 유저가 원하는 사례를 저장목록에 저장할 수 있게 함
    //@PostMapping("/bookmark")
    //public String bookMark(@RequestParam String caseId, HttpSession session) {
       // User user = userService.checkUser(session);

       // bookmarkService.addBookmark(user.getId(), caseId);
       // return "redirect:/cases/cases";
   // }
}
