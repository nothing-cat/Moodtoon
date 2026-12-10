package com.moodtoon.admin;

import com.moodtoon.admin.AdminModels.WebtoonEntry;
import com.moodtoon.admin.AdminModels.WebtoonInput;
import com.moodtoon.auth.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AdminWebtoonController {
    private final AdminWebtoonService admin;

    public AdminWebtoonController(AdminWebtoonService admin) {
        this.admin = admin;
    }

    @GetMapping("/admin/webtoons")
    public List<WebtoonEntry> webtoons(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "") String title,
                                      HttpServletRequest request) {
        return admin.webtoons(page, title, SessionUser.id(request));
    }

    @PostMapping("/admin/webtoons")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> createWebtoon(@RequestBody WebtoonInput input, HttpServletRequest request) {
        return admin.createWebtoon(input, SessionUser.id(request));
    }

    @PutMapping("/admin/webtoons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateWebtoon(@PathVariable String id, @RequestBody WebtoonInput input,
                              HttpServletRequest request) {
        admin.updateWebtoon(id, input, SessionUser.id(request));
    }

    @DeleteMapping("/admin/webtoons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWebtoon(@PathVariable String id, HttpServletRequest request) {
        admin.deleteWebtoon(id, SessionUser.id(request));
    }
}
