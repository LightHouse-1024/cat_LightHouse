package light.house.basic.controller;

import light.house.basic.common.Result;
import light.house.basic.service.DatabaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DbController {

    private final DatabaseService databaseService;

    @PostMapping("/db")
    public Result<Object> db(@RequestBody Map<String, Object> params) {
        String collection = String.valueOf(params.getOrDefault("collection", ""));
        if (collection.isEmpty()) return Result.fail("collection 不能为空");
        return Result.ok(databaseService.execute(params));
    }
}
