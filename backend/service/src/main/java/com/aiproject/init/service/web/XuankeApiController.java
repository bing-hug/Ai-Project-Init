package com.aiproject.init.service.web;

import com.aiproject.init.contract.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 全站唯一入口：GET 读、POST JSON 写、POST multipart 上传。
 * 二进制接口（图片 / Excel / 二维码 PNG）直接返回字节，不再包信封。
 */
@RestController
@RequestMapping("/xuankeApi")
public class XuankeApiController {

    private final ApiRouter router;

    public XuankeApiController(ApiRouter router) {
        this.router = router;
    }

    @GetMapping
    public Object get(@RequestParam Map<String, String> params, HttpServletRequest request) {
        return dispatch(params, Map.of(), null, request);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Object postJson(@RequestParam Map<String, String> params,
            @RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        return dispatch(params, body == null ? Map.of() : body, null, request);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Object postMultipart(@RequestParam Map<String, String> params,
            @RequestPart(value = "file", required = false) MultipartFile file,
            HttpServletRequest request) {
        return dispatch(params, Map.of(), file, request);
    }

    @PostMapping
    public Object postEmpty(@RequestParam Map<String, String> params, HttpServletRequest request) {
        return dispatch(params, Map.of(), null, request);
    }

    private Object dispatch(Map<String, String> params, Map<String, Object> body, MultipartFile file,
            HttpServletRequest request) {
        String cmd = params.get("cmd");
        String mode = params.get("mode");
        Object data = router.dispatch(cmd, mode, params, body, file, request);
        if (data instanceof ApiResponse<?> || data instanceof org.springframework.http.ResponseEntity<?>) {
            return data;
        }
        return ApiResponse.ok(data);
    }
}
