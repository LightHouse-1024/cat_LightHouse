package light.house.basic.service.impl;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import light.house.basic.dao.mapper.CatMapper;
import light.house.basic.dao.mapper.SettingMapper;
import light.house.basic.entity.Cat;
import light.house.basic.entity.Setting;
import light.house.basic.service.RelationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RelationServiceImpl implements RelationService {

    private final CatMapper catMapper;
    private final SettingMapper settingMapper;

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> operate(Map<String, Object> params) {
        String op = String.valueOf(params.getOrDefault("op", "add"));
        String sourceId = String.valueOf(params.getOrDefault("source_id", ""));
        String targetId = String.valueOf(params.getOrDefault("target_id", ""));
        // 兼容前端 type / relation_name 两种字段名
        String type = String.valueOf(params.getOrDefault("type", params.getOrDefault("relation_name", "")));

        if ("get".equals(op)) {
            // 返回当前规则
            return Map.of("ok", true, "rules", loadRulesFromDb());
        }

        if (sourceId.isEmpty() || targetId.isEmpty()) {
            throw new RuntimeException("source_id 或 target_id 不能为空");
        }

        Cat sourceCat = catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, sourceId));
        Cat targetCat = catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, targetId));

        if (sourceCat == null) throw new RuntimeException("源猫不存在: " + sourceId);
        if (targetCat == null) throw new RuntimeException("目标猫不存在: " + targetId);

        switch (op) {
            case "add": {
                // 验证关系类型是否在规则中定义
                List<Map<String, Object>> rules = loadRulesFromDb();
                if (!rules.isEmpty()) {
                    boolean exists = rules.stream().anyMatch(r -> type.equals(r.get("name")));
                    if (!exists) throw new RuntimeException("关系类型[" + type + "]未定义，请先在后台添加");
                }
                addRelation(sourceCat, targetCat, type);
                // 尝试计算反向关系
                String inverseName = computeInverse(rules, type, sourceCat.getGender());
                if (inverseName != null && !inverseName.isEmpty()) {
                    addRelation(targetCat, sourceCat, inverseName);
                }
                break;
            }
            case "remove": {
                removeRelation(sourceCat, targetCat, type);
                removeRelation(targetCat, sourceCat, null); // 移除所有对向关系
                break;
            }
            case "update": {
                List<Map<String, Object>> rules = loadRulesFromDb();
                if (!rules.isEmpty()) {
                    boolean exists = rules.stream().anyMatch(r -> type.equals(r.get("name")));
                    if (!exists) throw new RuntimeException("关系类型[" + type + "]未定义");
                }
                updateRelation(sourceCat, targetCat, type);
                break;
            }
        }
        return Map.of("ok", true);
    }

    /**
     * 从 setting 表加载关系规则
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loadRulesFromDb() {
        Setting setting = settingMapper.selectOne(
            new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, "relation"));
        if (setting == null || setting.getSettingValue() == null) return new ArrayList<>();
        try {
            JSONObject json = JSONUtil.parseObj(setting.getSettingValue());
            if (json.containsKey("rules")) {
                return (List) JSONUtil.toList(json.getJSONArray("rules"), Map.class);
            }
        } catch (Exception ignored) {}
        return new ArrayList<>();
    }

    /**
     * 根据规则计算反向关系名称
     */
    private String computeInverse(List<Map<String, Object>> rules, String forwardName, String sourceGender) {
        Map<String, Object> rule = rules.stream()
            .filter(r -> forwardName.equals(r.get("name")))
            .findFirst().orElse(null);
        if (rule == null) return null;
        String strategy = String.valueOf(rule.getOrDefault("strategy", "mirror"));
        if ("mirror".equals(strategy)) {
            String inv = String.valueOf(rule.getOrDefault("inverse", ""));
            return inv.isEmpty() ? forwardName : inv;
        }
        if ("mapped".equals(strategy)) {
            String gender = sourceGender != null ? sourceGender : "未知";
            if ("公".equals(gender)) {
                String v = String.valueOf(rule.getOrDefault("inverse_male", ""));
                return v.isEmpty() ? null : v;
            } else if ("母".equals(gender)) {
                String v = String.valueOf(rule.getOrDefault("inverse_female", ""));
                return v.isEmpty() ? null : v;
            } else {
                String v = String.valueOf(rule.getOrDefault("inverse_any", ""));
                return v.isEmpty() ? null : v;
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addRelation(Cat source, Cat target, String type) {
        List<Map<String, Object>> relations = parseRelations(source.getRelations());
        Map<String, Object> rel = new LinkedHashMap<>();
        rel.put("cat_id", target.getCloudId()); rel.put("type", type);
        relations.add(rel);
        source.setRelations(JSONUtil.toJsonStr(relations));
        catMapper.updateById(source);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void removeRelation(Cat source, Cat target, String type) {
        List<Map<String, Object>> relations = parseRelations(source.getRelations());
        if (type == null || type.isEmpty()) {
            relations.removeIf(r -> target.getCloudId().equals(r.get("cat_id")));
        } else {
            relations.removeIf(r -> target.getCloudId().equals(r.get("cat_id")) && type.equals(r.get("type")));
        }
        source.setRelations(JSONUtil.toJsonStr(relations));
        catMapper.updateById(source);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void updateRelation(Cat source, Cat target, String type) {
        List<Map<String, Object>> relations = parseRelations(source.getRelations());
        for (Map<String, Object> r : relations) {
            if (target.getCloudId().equals(r.get("cat_id"))) { r.put("type", type); break; }
        }
        source.setRelations(JSONUtil.toJsonStr(relations));
        catMapper.updateById(source);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private List<Map<String, Object>> parseRelations(String json) {
        if (json == null || json.isEmpty()) return new ArrayList<>();
        try { return (List) JSONUtil.toList(JSONUtil.parseArray(json), Map.class); } catch (Exception e) { return new ArrayList<>(); }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> manageRules(Map<String, Object> params) {
        String op = String.valueOf(params.getOrDefault("op", ""));
        Map<String, Object> rule = (Map<String, Object>) params.get("rule");
        String oldName = String.valueOf(params.getOrDefault("oldName", ""));

        // 读取当前规则
        Setting setting = settingMapper.selectOne(
            new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, "relation"));
        
        List<Map<String, Object>> rules = new ArrayList<>();
        List<String> types = new ArrayList<>();
        if (setting != null && setting.getSettingValue() != null) {
            JSONObject json = JSONUtil.parseObj(setting.getSettingValue());
            if (json.containsKey("rules")) {
                rules = (List) JSONUtil.toList(json.getJSONArray("rules"), Map.class);
            }
            if (json.containsKey("types")) {
                JSONArray ta = json.getJSONArray("types");
                if (ta != null) ta.forEach(v -> types.add(String.valueOf(v)));
            }
        }

        switch (op) {
            case "create": {
                if (rule == null || !rule.containsKey("name")) {
                    return Map.of("ok", false, "msg", "关系规则数据无效");
                }
                String name = String.valueOf(rule.get("name"));
                boolean exists = rules.stream().anyMatch(r -> name.equals(r.get("name")));
                if (exists) return Map.of("ok", false, "msg", "关系 [" + name + "] 已存在");
                rules.add(rule);
                break;
            }
            case "update": {
                if (rule == null || !rule.containsKey("name") || oldName.isEmpty()) {
                    return Map.of("ok", false, "msg", "关系数据或旧名称缺失");
                }
                String name = String.valueOf(rule.get("name"));
                int idx = -1;
                for (int i = 0; i < rules.size(); i++) {
                    if (oldName.equals(rules.get(i).get("name"))) { idx = i; break; }
                }
                if (idx == -1) return Map.of("ok", false, "msg", "关系 [" + oldName + "] 不存在");
                if (!oldName.equals(name)) {
                    boolean exists = rules.stream().anyMatch(r -> name.equals(r.get("name")));
                    if (exists) return Map.of("ok", false, "msg", "关系 [" + name + "] 已存在");
                }
                rules.set(idx, rule);
                break;
            }
            case "delete": {
                if (rule == null || !rule.containsKey("name")) {
                    return Map.of("ok", false, "msg", "关系名称缺失");
                }
                String nameToDelete = String.valueOf(rule.get("name"));
                // 检查是否在使用
                // (简化: 不检查使用情况)
                rules.removeIf(r -> nameToDelete.equals(r.get("name")));
                break;
            }
            default:
                return Map.of("ok", false, "msg", "未知操作: " + op);
        }

        // 写入数据库
        JSONObject saveJson = new JSONObject();
        saveJson.set("rules", rules);
        saveJson.set("types", types);
        
        if (setting == null) {
            setting = new Setting();
            setting.setSettingKey("relation");
            setting.setSettingValue(saveJson.toStringPretty());
            setting.setMdate(LocalDateTime.now());
            settingMapper.insert(setting);
        } else {
            setting.setSettingValue(saveJson.toStringPretty());
            setting.setMdate(LocalDateTime.now());
            settingMapper.updateById(setting);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("msg", op + " 操作成功");
        result.put("result", true);
        result.put("data", Map.of("rules", rules, "types", types));
        return result;
    }
}
