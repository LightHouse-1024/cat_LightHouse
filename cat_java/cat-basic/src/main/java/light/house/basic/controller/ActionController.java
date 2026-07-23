package light.house.basic.controller;

import light.house.basic.common.Result;
import light.house.basic.entity.Science;
import light.house.basic.dao.mapper.ScienceMapper;
import light.house.basic.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/action")
@RequiredArgsConstructor
public class ActionController {

    private final UserService userService;
    private final CatService catService;
    private final PhotoService photoService;
    private final BadgeService badgeService;
    private final VaccineService vaccineService;
    private final RelationService relationService;
    private final SendMsgService sendMsgService;
    private final ContentCheckService contentCheckService;
    private final MpCodeService mpCodeService;
    private final ScienceMapper scienceMapper;
    private final DatabaseService databaseService;

    /**
     * 从请求体或 JWT token 中获取 openid
     * 优先使用请求体中的 openid，如果为空则从 auth 拦截器设置的 request attribute 中获取
     */
    private String resolveOpenid(Map<String, Object> params, HttpServletRequest request) {
        String openid = String.valueOf(params.getOrDefault("openid", ""));
        if (openid == null || openid.isEmpty() || "null".equals(openid)) {
            Object attr = request.getAttribute("openid");
            if (attr != null) openid = String.valueOf(attr);
        }
        return openid;
    }

    @PostMapping("/curdOp")
    public Result<Object> curdOp(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        // 确保 curdOp 中有 openid（某些操作如 add 需要）
        String openid = resolveOpenid(params, request);
        if (openid != null && !openid.isEmpty()) {
            params.put("openid", openid);
        }
        return Result.ok(databaseService.execute(params));
    }

    @PostMapping("/userOp")
    public Result<Object> userOp(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        String op = String.valueOf(params.getOrDefault("op", "get"));
        String openid = resolveOpenid(params, request);
        switch (op) {
            case "get": return Result.ok(userService.getUserInfo(openid));
            case "update": {
                @SuppressWarnings("unchecked") Map<String, Object> user = (Map<String, Object>) params.get("user");
                userService.updateUser(openid, user != null ? user : params);
                return Result.ok();
            }
            case "updateRole":
                userService.updateRole(openid, Integer.parseInt(String.valueOf(params.getOrDefault("role", 0))));
                return Result.ok();
            default: return Result.fail("未知的用户操作: " + op);
        }
    }

    @PostMapping("/sendMsgV2")
    public Result<Map<String, Object>> sendMsgV2(@RequestBody Map<String, Object> params) {
        return Result.ok(sendMsgService.sendMsgV2(params));
    }

    @PostMapping("/getMpCode")
    public Result<Object> getMpCode(@RequestBody Map<String, Object> params) {
        return Result.ok(mpCodeService.getMpCode(params));
    }

    @PostMapping("/managePhoto")
    public Result<Map<String, Object>> managePhoto(@RequestBody Map<String, Object> params) {
        return Result.ok(photoService.managePhoto(params));
    }

    @PostMapping("/getAllSci")
    public Result<List<Science>> getAllSci() {
        return Result.ok(scienceMapper.selectList(null));
    }

    @PostMapping("/commentCheck")
    public Result<Map<String, Object>> commentCheck(@RequestBody Map<String, Object> params) {
        return Result.ok(contentCheckService.checkContent(params));
    }

    @PostMapping("/updateCat")
    public Result<Map<String, Object>> updateCat(@RequestBody Map<String, Object> params) {
        log.info("updateCat 收到请求, keys={}, cat_id={}", params.keySet(), params.get("cat_id"));
        return Result.ok(catService.updateCat(params));
    }

    @PostMapping("/getBadge")
    public Result<Map<String, Object>> getBadge(@RequestBody Map<String, Object> params) {
        return Result.ok(badgeService.getBadge(params));
    }

    @PostMapping("/giveBadge")
    public Result<Map<String, Object>> giveBadge(@RequestBody Map<String, Object> params) {
        return Result.ok(badgeService.giveBadge(params));
    }

    @PostMapping("/genBadgeCode")
    public Result<Map<String, Object>> genBadgeCode(@RequestBody Map<String, Object> params) {
        return Result.ok(badgeService.genBadgeCode(params));
    }

    @PostMapping("/getUserStats")
    public Result<Map<String, Object>> getUserStats(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        String openid = resolveOpenid(params, request);
        return Result.ok(userService.getUserStats(openid));
    }

    @PostMapping("/updateCatRating")
    public Result<Map<String, Object>> updateCatRating(@RequestBody Map<String, Object> params) {
        String catId = String.valueOf(params.getOrDefault("cat_id", ""));
        return Result.ok(catService.updateCatRating(catId));
    }

    @PostMapping("/getCatStats")
    public Result<Map<String, Object>> getCatStats() {
        return Result.ok(catService.getCatStats());
    }

    @PostMapping("/updateFollowCats")
    public Result<?> updateFollowCats(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        String openid = resolveOpenid(params, request);
        String updateCmd = String.valueOf(params.getOrDefault("updateCmd", "add"));
        String catId = String.valueOf(params.getOrDefault("catId", ""));
        userService.updateFollowCats(openid, updateCmd, catId);
        return Result.ok(true);
    }

    @PostMapping("/vaccineOp")
    public Result<Map<String, Object>> vaccineOp(@RequestBody Map<String, Object> params) {
        return Result.ok(vaccineService.operate(params));
    }

    @PostMapping("/catRelationOp")
    public Result<Map<String, Object>> catRelationOp(@RequestBody Map<String, Object> params) {
        return Result.ok(relationService.operate(params));
    }

    @PostMapping("/manageRelationRules")
    public Result<Map<String, Object>> manageRelationRules(@RequestBody Map<String, Object> params) {
        return Result.ok(relationService.manageRules(params));
    }

    @PostMapping("/initVaccineTypes")
    public Result<?> initVaccineTypes(@RequestBody Map<String, Object> params) {
        String[] types = {"猫三联", "狂犬疫苗", "猫瘟疫苗", "驱虫"};
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("vaccine_types", types);
        return Result.ok(result);
    }

    @PostMapping("/getURL")
    public Result<Map<String, Object>> getURL(@RequestBody Map<String, Object> params) {
        String openid = String.valueOf(params.getOrDefault("openid", ""));
        String fileName = String.valueOf(params.getOrDefault("fileName", ""));
        return Result.ok(photoService.getUploadUrl(openid, fileName));
    }

    @PostMapping("/getTempCOS")
    public Result<Map<String, Object>> getTempCOS() {
        return Result.ok(photoService.getTempCOS());
    }
}
