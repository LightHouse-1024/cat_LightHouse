package light.house.basic.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import light.house.basic.dao.mapper.BadgeDefMapper;
import light.house.basic.dao.mapper.BadgeMapper;
import light.house.basic.dao.mapper.SettingMapper;
import light.house.basic.entity.Badge;
import light.house.basic.entity.BadgeDef;
import light.house.basic.entity.Setting;
import light.house.basic.service.BadgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BadgeServiceImpl implements BadgeService {

    private final BadgeMapper badgeMapper;
    private final BadgeDefMapper badgeDefMapper;
    private final SettingMapper settingMapper;

    @Override
    public Map<String, Object> getBadge(Map<String, Object> params) {
        String openid = String.valueOf(params.get("openid"));
        int count = Integer.parseInt(String.valueOf(params.getOrDefault("count", 1)));
        String reason = String.valueOf(params.getOrDefault("reason", "checkIn"));

        List<BadgeDef> allDefs = badgeDefMapper.selectList(new LambdaQueryWrapper<>());
        if (allDefs.isEmpty()) return Map.of("ok", false, "msg", "管理员未配置徽章");

        List<Map<String, Object>> badges = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            BadgeDef def = allDefs.get(RandomUtil.randomInt(0, allDefs.size()));
            Badge badge = new Badge();
            badge.setCloudId(UUID.randomUUID().toString().replace("-", "").substring(0, 24));
            badge.setBadgeDefId(def.getCloudId());
            badge.setOpenid(openid);
            badge.setAcquireTime(LocalDateTime.now());
            badge.setReason(reason);
            badgeMapper.insert(badge);

            Map<String, Object> badgeInfo = new LinkedHashMap<>();
            badgeInfo.put("_id", badge.getCloudId());
            badgeInfo.put("badgeDef", def.getCloudId());
            badgeInfo.put("name", def.getName());
            badgeInfo.put("level", def.getLevel());
            badgeInfo.put("img", def.getImg());
            badges.add(badgeInfo);
        }
        return Map.of("ok", true, "badges", badges);
    }

    @Override
    public Map<String, Object> giveBadge(Map<String, Object> params) {
        String openid = String.valueOf(params.get("openid"));
        String catId = String.valueOf(params.get("catId"));
        String badgeDefId = String.valueOf(params.get("badgeDef"));

        Badge userBadge = badgeMapper.selectOne(new LambdaQueryWrapper<Badge>()
                .eq(Badge::getOpenid, openid)
                .eq(Badge::getBadgeDefId, badgeDefId)
                .isNull(Badge::getCatId));
        if (userBadge == null) throw new RuntimeException("你没有此徽章或徽章已赠出");

        userBadge.setCatId(catId);
        userBadge.setGivenTime(LocalDateTime.now());
        badgeMapper.updateById(userBadge);
        return Map.of("ok", true);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> genBadgeCode(Map<String, Object> params) {
        String code = RandomUtil.randomString(12).toUpperCase();
        Setting setting = settingMapper.selectOne(new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, "badge_codes"));

        Map<String, Object> codes = new LinkedHashMap<>();
        if (setting != null && setting.getSettingValue() != null) {
            try { codes = JSONUtil.toBean(setting.getSettingValue(), LinkedHashMap.class); } catch (Exception ignored) {}
        }

        Map<String, Object> codeInfo = new LinkedHashMap<>();
        codeInfo.put("badgeDef", params.get("badgeDef"));
        codeInfo.put("createdBy", params.get("openid"));
        codeInfo.put("createdAt", LocalDateTime.now().toString());
        codes.put(code, codeInfo);

        if (setting == null) { setting = new Setting(); setting.setSettingKey("badge_codes"); }
        setting.setSettingValue(JSONUtil.toJsonStr(codes));
        setting.setMdate(LocalDateTime.now());
        if (setting.getId() == null) settingMapper.insert(setting);
        else settingMapper.updateById(setting);

        return Map.of("code", code);
    }
}
