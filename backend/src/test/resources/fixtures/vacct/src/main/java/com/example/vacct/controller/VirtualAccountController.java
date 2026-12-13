package com.example.vacct.controller;

import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.example.vacct.dto.IssueReq;
import com.example.vacct.dto.IssueRes;
import com.example.vacct.service.VirtualAccountService;

@RestController
@RequestMapping("/api/vacct")
@RequiredArgsConstructor
public class VirtualAccountController {

    private final VirtualAccountService virtualAccountService;

    /** 가상계좌 발급 */
    @PostMapping("/issue")
    public IssueRes issue(@Valid @RequestBody IssueReq req) {
        return virtualAccountService.issue(req);
    }

    @PostMapping("/{acctNo}/close")
    public void close(@PathVariable("acctNo") String acctNo, @RequestParam(required = false) String reason) {
        virtualAccountService.close(acctNo, reason);
    }

    @RequestMapping(value = "/search", method = RequestMethod.GET)
    public Object search(@RequestParam String courtCode) {
        return virtualAccountService.search(courtCode);
    }
}
