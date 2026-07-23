package light.house.basic.service.impl;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import light.house.basic.dao.mapper.CatMapper;
import light.house.basic.dao.mapper.RatingMapper;
import light.house.basic.dao.mapper.SettingMapper;
import light.house.basic.entity.Cat;
import light.house.basic.entity.Rating;
import light.house.basic.entity.Setting;
import light.house.basic.service.CatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CatServiceImpl implements CatService {

    private final CatMapper catMapper;
    private final RatingMapper ratingMapper;
    private final SettingMapper settingMapper;

    @Override
    public List<Cat> list(Map<String, Object> where, Integer skip, Integer limit, Map<String, Object> sort) {
        LambdaQueryWrapper<Cat> wrapper = new LambdaQueryWrapper<>();
        buildWhere(wrapper, where);
        buildSort(wrapper, sort);
        if (skip != null && limit != null) {
            return catMapper.selectList(wrapper.last("LIMIT " + skip + "," + limit));
        }
        return catMapper.selectList(wrapper);
    }

    @Override
    public long count(Map<String, Object> where) {
        LambdaQueryWrapper<Cat> wrapper = new LambdaQueryWrapper<>();
        buildWhere(wrapper, where);
        return catMapper.selectCount(wrapper);
    }

    @Override
    public Cat getById(String id) {
        try { return catMapper.selectById(Long.parseLong(id)); }
        catch (NumberFormatException e) { return catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, id)); }
    }

    @Override
    public Cat getByCloudId(String cloudId) {
        return catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, cloudId));
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> updateCat(Map<String, Object> params) {
        // 前端传入: { cat: {...}, cat_id: "...", openid: "..." }
        Map<String, Object> catData = params.containsKey("cat") ? (Map<String, Object>) params.get("cat") : params;
        String catId = params.containsKey("cat_id") ? String.valueOf(params.getOrDefault("cat_id", "")) : String.valueOf(params.getOrDefault("_id", ""));

        if (catId.isEmpty() || "null".equals(catId)) {
            // 新建猫
            Cat newCat = new Cat();
            newCat.setCloudId(cn.hutool.core.util.IdUtil.objectId());
            applyFields(newCat, catData);
            // 生成 _no
            long count = catMapper.selectCount(null);
            String no = "c" + count;
            newCat.setNo(no);
            newCat.setMdate(LocalDateTime.now());
            catMapper.insert(newCat);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("insertedId", newCat.getCloudId());
            result.put("ok", true);
            return result;
        } else {
            // 更新猫
            Cat cat = getByCloudId(catId);
            if (cat == null) throw new RuntimeException("猫猫不存在");
            applyFields(cat, catData);
            cat.setMdate(LocalDateTime.now());
            catMapper.updateById(cat);
            return Map.of("ok", true);
        }
    }

    private void applyFields(Cat cat, Map<String, Object> data) {
        if (data.containsKey("name")) cat.setName(toStr(data.get("name")));
        if (data.containsKey("nickname")) cat.setNickname(toStr(data.get("nickname")));
        if (data.containsKey("campus")) cat.setCampus(toStr(data.get("campus")));
        if (data.containsKey("area")) cat.setArea(toStr(data.get("area")));
        if (data.containsKey("gender")) cat.setGender(toStr(data.get("gender")));
        if (data.containsKey("colour")) cat.setColour(toStr(data.get("colour")));
        if (data.containsKey("characteristics")) cat.setCharacteristics(toStr(data.get("characteristics")));
        if (data.containsKey("habit")) cat.setHabit(toStr(data.get("habit")));
        if (data.containsKey("tutorial")) cat.setTutorial(toStr(data.get("tutorial")));
        if (data.containsKey("birthday")) cat.setBirthday(toStr(data.get("birthday")));
        if (data.containsKey("adopt")) cat.setAdopt(parseInt(data.get("adopt")));
        if (data.containsKey("sterilized")) cat.setSterilized(parseInt(data.get("sterilized")));
        if (data.containsKey("missing")) cat.setMissing(parseInt(data.get("missing")));
        if (data.containsKey("to_star")) cat.setToStar(parseInt(data.get("to_star")));
        if (data.containsKey("popularity")) cat.setPopularity(parseInt(data.get("popularity")));
    }

    private String toStr(Object val) {
        if (val == null) return null;
        if (val instanceof String) return (String) val;
        // 数组/对象转JSON字符串存储
        if (val instanceof List || val instanceof Map) {
            return cn.hutool.json.JSONUtil.toJsonStr(val);
        }
        return String.valueOf(val);
    }

    private Integer parseInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(String.valueOf(val)); } catch (Exception e) { return 0; }
    }

    @Override
    public Map<String, Object> updateCatRating(String catCloudId) {
        Cat cat = getByCloudId(catCloudId);
        if (cat == null) return Collections.emptyMap();

        List<Rating> ratings = ratingMapper.selectList(new LambdaQueryWrapper<Rating>().eq(Rating::getCatId, catCloudId));
        int count = ratings.size();
        Map<String, Object> ratingObj = new LinkedHashMap<>();
        ratingObj.put("count", count);
        Map<String, Double> scores = new LinkedHashMap<>();

        double[] totals = new double[5];
        for (Rating r : ratings) {
            totals[0] += (r.getR1() != null ? r.getR1() : 0);
            totals[1] += (r.getR2() != null ? r.getR2() : 0);
            totals[2] += (r.getR3() != null ? r.getR3() : 0);
            totals[3] += (r.getR4() != null ? r.getR4() : 0);
            totals[4] += (r.getR5() != null ? r.getR5() : 0);
        }
        if (count > 0) {
            scores.put("r1", round(totals[0] / count, 2)); scores.put("r2", round(totals[1] / count, 2));
            scores.put("r3", round(totals[2] / count, 2)); scores.put("r4", round(totals[3] / count, 2));
            scores.put("r5", round(totals[4] / count, 2));
        } else {
            scores.put("r1", 0.0); scores.put("r2", 0.0); scores.put("r3", 0.0); scores.put("r4", 0.0); scores.put("r5", 0.0);
        }
        ratingObj.put("scores", scores);

        double avg = (totals[0] + totals[1] + totals[2] + totals[3] + totals[4]) / 5.0;
        if (count > 0) avg /= count;
        ratingObj.put("avgScore", round(avg, 2));
        ratingObj.put("avgScoreDisp", String.format("%.1f", round(avg, 1)));

        cat.setRating(JSONUtil.toJsonStr(ratingObj));
        catMapper.updateById(cat);
        return ratingObj;
    }

    @Override
    public Map<String, Object> getCatStats() {
        List<Cat> all = catMapper.selectList(new LambdaQueryWrapper<Cat>().ne(Cat::getDeleted, 1));

        // 读取 setting filter 配置
        List<String> campuses = new ArrayList<>(), colours = new ArrayList<>();
        List<Map<String, String>> areaConfigs = new ArrayList<>();
        Setting filterSetting = settingMapper.selectOne(new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, "filter"));
        if (filterSetting != null && filterSetting.getSettingValue() != null) {
            JSONObject filter = JSONUtil.parseObj(filterSetting.getSettingValue());
            JSONArray ca = filter.getJSONArray("campuses");
            if (ca != null) ca.forEach(v -> campuses.add(String.valueOf(v)));
            // 解析 area 配置（对象数组 [{name, campus}]）
            JSONArray ar = filter.getJSONArray("area");
            if (ar != null) {
                for (Object obj : ar) {
                    if (obj instanceof JSONObject) {
                        JSONObject ao = (JSONObject) obj;
                        Map<String, String> ac = new HashMap<>();
                        ac.put("name", ao.getStr("name"));
                        ac.put("campus", ao.getStr("campus"));
                        areaConfigs.add(ac);
                    }
                }
            }
            JSONArray co = filter.getJSONArray("colour");
            if (co != null) co.forEach(v -> colours.add(String.valueOf(v)));
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDate monthStart = LocalDate.of(now.getYear(), now.getMonth(), 1);
        LocalDateTime monthStartDt = monthStart.atStartOfDay();
        Date monthStartDate = Date.from(monthStartDt.atZone(ZoneId.systemDefault()).toInstant());

        // 现存猫条件: adopt!=1, to_star!=1, missing!=1
        List<Cat> currentCats = new ArrayList<>();
        for (Cat c : all) {
            if (!Objects.equals(c.getAdopt(), 1) && !Objects.equals(c.getToStar(), 1) && !Objects.equals(c.getMissing(), 1)) {
                currentCats.add(c);
            }
        }

        // 基础统计
        long total = all.size();
        long sterilized = 0, missing = 0, adopted = 0, deceased = 0, currentSterilized = 0;
        for (Cat c : all) {
            if (Objects.equals(c.getSterilized(), 1)) sterilized++;
            if (Objects.equals(c.getMissing(), 1)) missing++;
            if (Objects.equals(c.getAdopt(), 1)) adopted++;
            if (Objects.equals(c.getToStar(), 1)) deceased++;
        }
        for (Cat c : currentCats) {
            if (Objects.equals(c.getSterilized(), 1)) currentSterilized++;
        }

        Map<String, Object> basic = new LinkedHashMap<>();
        basic.put("total", total);
        basic.put("sterilized", sterilized);
        basic.put("missing", missing);
        basic.put("adopted", adopted);
        basic.put("deceased", deceased);
        basic.put("current", (long) currentCats.size());
        basic.put("currentSterilized", currentSterilized);

        // 比率
        Map<String, Object> rates = new LinkedHashMap<>();
        rates.put("sterilization", calcRate(sterilized, total));
        rates.put("currentSterilization", calcRate(currentSterilized, currentCats.size()));
        rates.put("adoption", calcRate(adopted, total));

        // 性别
        long male = 0, female = 0;
        List<String> unknownCats = new ArrayList<>();
        for (Cat c : all) {
            if ("公".equals(c.getGender())) male++;
            else if ("母".equals(c.getGender())) female++;
            else unknownCats.add(c.getName() != null ? c.getName() : "未命名");
        }
        long totalGender = male + female + unknownCats.size();
        Map<String, Object> gender = new LinkedHashMap<>();
        gender.put("male", Map.of("count", male, "rate", calcRate(male, totalGender)));
        gender.put("female", Map.of("count", female, "rate", calcRate(female, totalGender)));
        gender.put("unknown", Map.of("count", (long) unknownCats.size(), "rate", calcRate(unknownCats.size(), totalGender), "cats", unknownCats));

        // 本月数据（数据库无时间字段，默认为0）
        Map<String, Object> month = new LinkedHashMap<>();
        month.put("newCats", 0L); month.put("sterilized", 0L);
        month.put("adopted", 0L); month.put("missing", 0L); month.put("deceased", 0L);
        List<Map<String, Object>> events = new ArrayList<>();

        // 校区统计
        List<Map<String, Object>> campusList = new ArrayList<>();
        for (String campus : campuses) {
            long cTotal = 0, cSterilized = 0;
            List<Cat> campusCats = new ArrayList<>();
            for (Cat c : all) {
                if (campus.equals(c.getCampus())) { campusCats.add(c); cTotal++; if (Objects.equals(c.getSterilized(), 1)) cSterilized++; }
            }
            List<Map<String, Object>> areaList = new ArrayList<>();
            for (Map<String, String> areaCfg : areaConfigs) {
                if (!campus.equals(areaCfg.get("campus"))) continue;
                String areaName = areaCfg.get("name");
                List<Cat> areaCats = new ArrayList<>();
                for (Cat c : campusCats) {
                    if (areaName.equals(c.getArea())) areaCats.add(c);
                }
                if (areaCats.isEmpty()) continue;
                long aSterilized = 0;
                for (Cat c : areaCats) { if (Objects.equals(c.getSterilized(), 1)) aSterilized++; }
                // 性别
                long aMale = 0, aFemale = 0, aUnknown = 0;
                for (Cat c : areaCats) {
                    if ("公".equals(c.getGender())) aMale++; else if ("母".equals(c.getGender())) aFemale++; else aUnknown++;
                }
                Map<String, Object> tnrData = calcTNRIndex(areaCats, monthStartDate);
                Map<String, Object> areaStats = new LinkedHashMap<>();
                areaStats.put("area", areaName);
                areaStats.put("count", (long) areaCats.size());
                areaStats.put("gender", Map.of("male", aMale, "female", aFemale, "unknown", aUnknown));
                areaStats.put("sterilized", aSterilized);
                areaStats.put("tnrIndex", tnrData.get("index"));
                areaStats.put("tnrDetail", tnrData.get("detail"));
                areaList.add(areaStats);
            }
            Map<String, Object> campusStats = new LinkedHashMap<>();
            campusStats.put("campus", campus);
            campusStats.put("count", cTotal);
            campusStats.put("sterilized", cSterilized);
            campusStats.put("sterilizationRate", calcRate(cSterilized, cTotal));
            campusStats.put("areas", areaList);
            campusList.add(campusStats);
        }

        // 花色统计
        List<Map<String, Object>> colourList = new ArrayList<>();
        for (String colour : colours) {
            long count = 0;
            for (Cat c : all) { if (colour.equals(c.getColour())) count++; }
            colourList.add(Map.of("colour", colour, "count", count));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("basic", basic);
        data.put("rates", rates);
        data.put("gender", gender);
        data.put("month", month);
        data.put("campus", campusList);
        data.put("colour", colourList);
        data.put("events", events);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("success", true);
        stats.put("data", data);
        return stats;
    }

    private float calcRate(long numerator, long denominator) {
        if (denominator <= 0) return 0;
        return Float.parseFloat(String.format("%.1f", (float) numerator / denominator * 100));
    }

    private float calcRate(int numerator, int denominator) {
        return calcRate((long) numerator, (long) denominator);
    }

    private String formatEventDate(Date date) {
        if (date == null) return "";
        long diff = System.currentTimeMillis() - date.getTime();
        long mins = diff / (1000 * 60);
        if (mins < 60) return mins + "分钟前";
        long hours = diff / (1000 * 60 * 60);
        if (hours < 24) return hours + "小时前";
        long days = diff / (1000 * 60 * 60 * 24);
        if (days < 7) return days + "天前";
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        return (cal.get(Calendar.MONTH) + 1) + "月" + cal.get(Calendar.DAY_OF_MONTH) + "日";
    }

    private Map<String, Object> calcTNRIndex(List<Cat> allCats, Date monthStart) {
        // 简化版 TNR 指数（数据库无时间字段）
        long totalCats = Math.max(allCats.size(), 1);
        long sterilized = allCats.stream().filter(c -> Objects.equals(c.getSterilized(), 1)).count();
        long adopted = allCats.stream().filter(c -> Objects.equals(c.getAdopt(), 1)).count();
        long missing = allCats.stream().filter(c -> Objects.equals(c.getMissing(), 1)).count();
        long deceased = allCats.stream().filter(c -> Objects.equals(c.getToStar(), 1)).count();

        float sterilizationRate = calcRate(sterilized, totalCats);
        float adoptionRate = calcRate(adopted, totalCats);
        float survivalRate = 100 - calcRate(deceased, totalCats);
        float registrationRate = 100 - calcRate(missing + deceased, totalCats);

        float baseScore = sterilizationRate * 0.4f;
        float qualityScore = (100 * 0.4f + adoptionRate * 0.3f + survivalRate * 0.2f + registrationRate * 0.1f) * 0.6f;
        int finalScore = Math.min(Math.round(baseScore + qualityScore), 100);

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("sterilization_rate", String.format("%.1f", sterilizationRate));
        detail.put("net_sterilization_rate", String.format("%.1f", sterilizationRate));
        detail.put("growth_rate", "0.0");
        detail.put("adoption_rate", String.format("%.1f", adoptionRate));
        detail.put("survival_rate", String.format("%.1f", survivalRate));
        detail.put("registration_rate", String.format("%.1f", registrationRate));
        detail.put("base_score", String.format("%.1f", baseScore));
        detail.put("quality_score", String.format("%.1f", qualityScore));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("index", finalScore);
        result.put("detail", detail);
        return result;
    }

    private void buildWhere(LambdaQueryWrapper<Cat> wrapper, Map<String, Object> where) {
        if (where == null) return;
        where.forEach((key, val) -> {
            if (val == null || "".equals(val)) return;
            switch (key) {
                case "campus": wrapper.eq(Cat::getCampus, val); break;
                case "area": wrapper.eq(Cat::getArea, val); break;
                case "gender": wrapper.eq(Cat::getGender, val); break;
                case "adopt": wrapper.eq(Cat::getAdopt, Integer.parseInt(String.valueOf(val))); break;
                case "sterilized": wrapper.eq(Cat::getSterilized, Integer.parseInt(String.valueOf(val))); break;
                case "missing": wrapper.eq(Cat::getMissing, Integer.parseInt(String.valueOf(val))); break;
            }
        });
    }

    private void buildSort(LambdaQueryWrapper<Cat> wrapper, Map<String, Object> sort) {
        if (sort == null || sort.isEmpty()) { wrapper.orderByAsc(Cat::getNo); return; }
        sort.forEach((key, dir) -> {
            boolean asc = !"desc".equalsIgnoreCase(String.valueOf(dir));
            switch (key) {
                case "popularity": wrapper.orderBy(true, asc, Cat::getPopularity); break;
                case "followCount": wrapper.orderBy(true, asc, Cat::getFollowCount); break;
                case "photo_count_total": wrapper.orderBy(true, asc, Cat::getPhotoCountTotal); break;
                case "mdate": wrapper.orderBy(true, asc, Cat::getMdate); break;
                default: wrapper.orderBy(true, asc, Cat::getNo); break;
            }
        });
    }

    private double round(double val, int scale) {
        return BigDecimal.valueOf(val).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }
}
