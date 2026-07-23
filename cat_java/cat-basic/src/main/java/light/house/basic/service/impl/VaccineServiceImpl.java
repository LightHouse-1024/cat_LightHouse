package light.house.basic.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import light.house.basic.dao.mapper.CatMapper;
import light.house.basic.dao.mapper.VaccineMapper;
import light.house.basic.dao.mapper.SettingMapper;
import light.house.basic.entity.Cat;
import light.house.basic.entity.Vaccine;
import light.house.basic.entity.Setting;
import light.house.basic.service.VaccineService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class VaccineServiceImpl implements VaccineService {

    private final VaccineMapper vaccineMapper;
    private final CatMapper catMapper;
    private final SettingMapper settingMapper;

    @Override
    public Map<String, Object> operate(Map<String, Object> params) {
        String operation = String.valueOf(params.getOrDefault("operation", "list"));
        String catId = String.valueOf(params.getOrDefault("cat_id", ""));
        switch (operation) {
            case "list": return listVaccines(catId);
            case "get": return getVaccine(String.valueOf(params.getOrDefault("vaccine_id", "")));
            case "add": return addVaccine(params);
            case "update": return updateVaccine(params);
            case "delete": case "remove": return deleteVaccine(params);
            case "getTypes": return getTypes();
            case "addType": return addType(String.valueOf(params.getOrDefault("type", "")));
            case "removeType": return removeType(String.valueOf(params.getOrDefault("type", "")));
            case "listVaccinatedCats": return listVaccinatedCats(params);
            default: throw new RuntimeException("未知的疫苗操作: " + operation);
        }
    }

    private Map<String, Object> listVaccines(String catId) {
        LambdaQueryWrapper<Vaccine> wrapper = new LambdaQueryWrapper<>();
        if (catId != null && !catId.isEmpty()) wrapper.eq(Vaccine::getCatId, catId);
        wrapper.orderByDesc(Vaccine::getVaccineDate);
        return Map.of("result", true, "data", vaccineMapper.selectList(wrapper));
    }

    private Map<String, Object> addVaccine(Map<String, Object> params) {
        Vaccine v = new Vaccine();
        v.setCloudId(UUID.randomUUID().toString().replace("-", "").substring(0, 24));
        v.setCatId(String.valueOf(params.getOrDefault("cat_id", "")));
        fill(v, params);
        v.setCreatedBy(String.valueOf(params.get("openid")));
        v.setCreatedAt(LocalDateTime.now());
        v.setUpdatedAt(LocalDateTime.now());
        vaccineMapper.insert(v);
        return Map.of("ok", true, "_id", v.getCloudId());
    }

    private Map<String, Object> updateVaccine(Map<String, Object> params) {
        String id = String.valueOf(params.getOrDefault("_id", ""));
        Vaccine v = vaccineMapper.selectOne(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getCloudId, id));
        if (v == null) throw new RuntimeException("疫苗记录不存在");
        fill(v, params);
        v.setUpdatedAt(LocalDateTime.now());
        vaccineMapper.updateById(v);
        return Map.of("ok", true);
    }

    private Map<String, Object> deleteVaccine(Map<String, Object> params) {
        String id = String.valueOf(params.getOrDefault("_id", ""));
        vaccineMapper.delete(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getCloudId, id));
        return Map.of("ok", true);
    }

    private void fill(Vaccine v, Map<String, Object> data) {
        if (data.containsKey("vaccine_type")) v.setVaccineType(String.valueOf(data.get("vaccine_type")));
        if (data.containsKey("vaccine_date")) v.setVaccineDate(String.valueOf(data.get("vaccine_date")));
        if (data.containsKey("expire_date")) v.setExpireDate(String.valueOf(data.get("expire_date")));
        if (data.containsKey("next_vaccine_date")) v.setNextVaccineDate(String.valueOf(data.get("next_vaccine_date")));
        if (data.containsKey("location")) v.setLocation(String.valueOf(data.get("location")));
        if (data.containsKey("remarks")) v.setRemarks(String.valueOf(data.get("remarks")));
    }

    private Map<String, Object> getVaccine(String vaccineId) {
        Vaccine v = vaccineMapper.selectOne(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getCloudId, vaccineId));
        if (v == null) return Map.of("result", false, "msg", "疫苗记录不存在");
        return Map.of("result", true, "data", v);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getTypes() {
        Setting s = settingMapper.selectOne(new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, "vaccine_type"));
        if (s == null) return Map.of("result", true, "data", Map.of("types", List.of("猫三联", "狂犬疫苗", "猫瘟疫苗", "驱虫")));
        Map<String, Object> parsed = cn.hutool.json.JSONUtil.parseObj(s.getSettingValue());
        return Map.of("result", true, "data", parsed);
    }

    private Map<String, Object> addType(String newType) {
        if (newType.isEmpty()) return Map.of("result", false, "msg", "缺少类型");
        Setting s = settingMapper.selectOne(new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, "vaccine_type"));
        List<String> types = new ArrayList<>();
        if (s != null && s.getSettingValue() != null) {
            try { types = cn.hutool.json.JSONUtil.toList(cn.hutool.json.JSONUtil.parseArray(s.getSettingValue()), String.class); } catch (Exception ignored) {}
        }
        if (types.contains(newType)) return Map.of("result", false, "msg", "类型已存在");
        types.add(newType);
        if (s == null) {
            s = new Setting();
            s.setSettingKey("vaccine_type");
            s.setSettingValue(cn.hutool.json.JSONUtil.toJsonStr(types));
            settingMapper.insert(s);
        } else {
            s.setSettingValue(cn.hutool.json.JSONUtil.toJsonStr(types));
            settingMapper.updateById(s);
        }
        return Map.of("result", true, "data", types);
    }

    private Map<String, Object> removeType(String typeToRemove) {
        if (typeToRemove.isEmpty()) return Map.of("result", false, "msg", "缺少类型");
        Setting s = settingMapper.selectOne(new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, "vaccine_type"));
        if (s == null) return Map.of("result", false, "msg", "类型不存在");
        List<String> types = new ArrayList<>();
        try { types = cn.hutool.json.JSONUtil.toList(cn.hutool.json.JSONUtil.parseArray(s.getSettingValue()), String.class); } catch (Exception ignored) {}
        if (!types.contains(typeToRemove)) return Map.of("result", false, "msg", "类型不存在");
        Long inUse = vaccineMapper.selectCount(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getVaccineType, typeToRemove));
        if (inUse != null && inUse > 0) return Map.of("result", false, "msg", "该疫苗类型正在使用中，无法删除");
        types.remove(typeToRemove);
        s.setSettingValue(cn.hutool.json.JSONUtil.toJsonStr(types));
        settingMapper.updateById(s);
        return Map.of("result", true, "data", types);
    }

    private Map<String, Object> listVaccinatedCats(Map<String, Object> params) {
        String vaccineType = String.valueOf(params.getOrDefault("vaccine_type", ""));
        LambdaQueryWrapper<Vaccine> vw = new LambdaQueryWrapper<>();
        if (!vaccineType.isEmpty()) vw.eq(Vaccine::getVaccineType, vaccineType);
        vw.orderByDesc(Vaccine::getVaccineDate);
        List<Vaccine> vaccines = vaccineMapper.selectList(vw);
        if (vaccines.isEmpty()) return Map.of("result", true, "data", List.of());

        // 去重猫 ID
        List<String> catIds = vaccines.stream().map(Vaccine::getCatId).distinct().toList();
        List<Cat> cats = catMapper.selectList(new LambdaQueryWrapper<Cat>().in(Cat::getCloudId, catIds).ne(Cat::getDeleted, 1));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Cat cat : cats) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("_id", cat.getCloudId());
            item.put("name", cat.getName());
            item.put("campus", cat.getCampus());
            item.put("area", cat.getArea());
            // 找该猫最新疫苗
            vaccines.stream().filter(v -> cat.getCloudId().equals(v.getCatId())).findFirst().ifPresent(lv -> {
                item.put("last_vaccine", Map.of(
                    "vaccine_type", lv.getVaccineType() != null ? lv.getVaccineType() : "",
                    "vaccine_date", lv.getVaccineDate() != null ? lv.getVaccineDate() : ""
                ));
            });
            result.add(item);
        }
        return Map.of("result", true, "data", result);
    }
}
