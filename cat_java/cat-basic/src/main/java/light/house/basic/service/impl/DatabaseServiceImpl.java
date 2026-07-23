package light.house.basic.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import light.house.basic.dao.mapper.*;
import light.house.basic.entity.*;
import light.house.basic.service.DatabaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DatabaseServiceImpl implements DatabaseService {

    private final CatMapper catMapper;
    private final UserMapper userMapper;
    private final PhotoMapper photoMapper;
    private final CommentMapper commentMapper;
    private final FeedbackMapper feedbackMapper;
    private final InterMapper interMapper;
    private final BadgeMapper badgeMapper;
    private final BadgeDefMapper badgeDefMapper;
    private final BadgeRankMapper badgeRankMapper;
    private final RatingMapper ratingMapper;
    private final RewardMapper rewardMapper;
    private final NewsMapper newsMapper;
    private final ScienceMapper scienceMapper;
    private final VaccineMapper vaccineMapper;
    private final SettingMapper settingMapper;
    private final PhotoRankMapper photoRankMapper;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @SuppressWarnings("unchecked")
    public Object execute(Map<String, Object> params) {
        // 兼容 action 和 operation（curdOp 使用 operation）
        String action = mapAction(params);
        String collection = String.valueOf(params.getOrDefault("collection", ""));

        // query/where 可能是 Map 或 List，兼容两种格式
        Map<String, Object> query = extractQuery(params);

        int skip = Integer.parseInt(String.valueOf(params.getOrDefault("skip", 0)));
        int limit = Integer.parseInt(String.valueOf(params.getOrDefault("limit", 20)));

        switch (action) {
            case "find": return find(collection, query, skip, limit, params);
            case "findOne": return findOne(collection, query, params);
            case "count": return count(collection, query);
            case "add": return add(collection, params);
            case "update": return update(collection, params);
            case "delete": return delete(collection, query);
            case "remove": return remove(collection, params);
            case "set": return set(collection, params);
            case "inc": return inc(collection, params);
            case "aggregate": return aggregate(collection, params);
            default: throw new RuntimeException("未知的数据操作: " + action);
        }
    }

    /**
     * 兼容 action (db 方式) 和 operation (curdOp 方式)
     * operation: read → find, add/update/delete 保持一致
     */
    private String mapAction(Map<String, Object> params) {
        String action = String.valueOf(params.getOrDefault("action", ""));
        if (!action.isEmpty()) {
            // 兼容 EMAS 云函数的 read 操作
            if (action.equals("read")) return "find";
            return action;
        }

        String operation = String.valueOf(params.getOrDefault("operation", "find"));
        if (operation.equals("read")) return "find";
        if (operation.equals("remove")) return "remove";
        if (operation.equals("set")) return "set";
        if (operation.equals("inc")) return "inc";
        if (operation.equals("add") || operation.equals("update") || operation.equals("delete")) return operation;
        return "find";
    }

    /**
     * 从 params 提取查询条件，兼容 query / where / data 字段
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> extractQuery(Map<String, Object> params) {
        Object raw = params.getOrDefault("query", params.get("where"));
        if (raw instanceof Map) return (Map<String, Object>) raw;
        if (raw instanceof List) return new LinkedHashMap<>(); // 数组不适合作为查询条件
        return new LinkedHashMap<>();
    }

    // ==================== find / findOne / count ====================

    private Object find(String collection, Map<String, Object> query, int skip, int limit, Map<String, Object> params) {
        QueryWrapper<?> w = buildQuery(collection, query, params);
        // 处理 sort 参数
        Object sortObj = params.get("sort");
        if (sortObj instanceof Map) {
            Map<String, Object> sortMap = (Map<String, Object>) sortObj;
            StringBuilder orderBy = new StringBuilder("ORDER BY ");
            boolean first = true;
            for (Map.Entry<String, Object> entry : sortMap.entrySet()) {
                if (!first) orderBy.append(", ");
                first = false;
                String col = mapFieldName(entry.getKey(), collection);
                int dir = Integer.parseInt(String.valueOf(entry.getValue()));
                orderBy.append(col).append(dir < 0 ? " DESC" : " ASC");
            }
            w.last(orderBy.toString());
        }
        if (limit > 0) w.last("LIMIT " + skip + "," + limit);
        return selectList(collection, w);
    }

    private Object findOne(String collection, Map<String, Object> query, Map<String, Object> params) {
        if ("setting".equals(collection)) return findSetting(query);
        QueryWrapper<?> w = buildQuery(collection, query, params);
        w.last("LIMIT 1");
        List<?> list = selectList(collection, w);
        return list.isEmpty() ? null : list.get(0);
    }

    private long count(String collection, Map<String, Object> query) {
        QueryWrapper<?> w = buildQuery(collection, query, null);
        switch (collection) {
            case "cat": return catMapper.selectCount((QueryWrapper<Cat>) w);
            case "photo": return photoMapper.selectCount((QueryWrapper<Photo>) w);
            case "user": return userMapper.selectCount((QueryWrapper<User>) w);
            case "comment": return commentMapper.selectCount((QueryWrapper<Comment>) w);
            case "feedback": return feedbackMapper.selectCount((QueryWrapper<Feedback>) w);
            case "inter": return interMapper.selectCount((QueryWrapper<Inter>) w);
            case "badge": return badgeMapper.selectCount((QueryWrapper<Badge>) w);
            case "badge_def": return badgeDefMapper.selectCount((QueryWrapper<BadgeDef>) w);
            case "badge_rank": return badgeRankMapper.selectCount((QueryWrapper<BadgeRank>) w);
            case "rating": return ratingMapper.selectCount((QueryWrapper<Rating>) w);
            case "reward": return rewardMapper.selectCount((QueryWrapper<Reward>) w);
            case "news": return newsMapper.selectCount((QueryWrapper<News>) w);
            case "science": return scienceMapper.selectCount((QueryWrapper<Science>) w);
            case "vaccine": return vaccineMapper.selectCount((QueryWrapper<Vaccine>) w);
            default: return 0L;
        }
    }

    // ==================== setting 特殊处理 ====================

    private Object findSetting(Map<String, Object> query) {
        String key = null;
        if (query != null) {
            Object idVal = query.getOrDefault("_id", query.get("setting_key"));
            if (idVal != null) key = String.valueOf(idVal);
        }

        Setting entity;
        if (key != null) {
            QueryWrapper<Setting> w = new QueryWrapper<>();
            w.eq("setting_key", key);
            entity = settingMapper.selectOne(w);
        } else {
            List<Setting> all = settingMapper.selectList(null);
            entity = all.isEmpty() ? null : all.get(0);
        }

        if (entity == null || entity.getSettingValue() == null) return null;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("_id", entity.getSettingKey());
        result.put("setting_key", entity.getSettingKey());
        result.put("id", entity.getId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = cn.hutool.json.JSONUtil.parseObj(entity.getSettingValue());
            result.putAll(parsed);
        } catch (Exception ignored) {
            result.put("setting_value", entity.getSettingValue());
        }
        return result;
    }

    /** 把 Setting 实体转成前端期望的 Map 格式（_id=setting_key, 解析 setting_value JSON） */
    private Map<String, Object> settingToMap(Setting entity) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("_id", entity.getSettingKey());
        result.put("setting_key", entity.getSettingKey());
        result.put("id", entity.getId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = cn.hutool.json.JSONUtil.parseObj(entity.getSettingValue());
            result.putAll(parsed);
        } catch (Exception ignored) {
            result.put("setting_value", entity.getSettingValue());
        }
        return result;
    }

    // ==================== 查询构建核心 ====================

    @SuppressWarnings("unchecked")
    private QueryWrapper<?> buildQuery(String collection, Map<String, Object> query, Map<String, Object> params) {
        QueryWrapper<?> w = new QueryWrapper<>();

        // 优先使用前端传入的 sort，否则使用默认排序
        if (params != null && params.containsKey("sort")) {
            Map<String, Object> sort = (Map<String, Object>) params.get("sort");
            for (Map.Entry<String, Object> e : sort.entrySet()) {
                int dir = Integer.parseInt(String.valueOf(e.getValue()));
                w.orderBy(true, dir == 1, mapFieldName(e.getKey(), collection));
            }
        } else {
            applyDefaultOrder(collection, w);
        }

        if (query == null || query.isEmpty()) return w;

        // 处理 $or / $and 等逻辑操作符
        applyLogicalOperators(w, query, collection);

        return w;
    }

    @SuppressWarnings("unchecked")
    private void applyLogicalOperators(QueryWrapper<?> w, Map<String, Object> query, String collection) {
        if (query.containsKey("$or")) {
            List<Map<String, Object>> orList = (List<Map<String, Object>>) query.get("$or");
            w.and(wrapper -> {
                for (int i = 0; i < orList.size(); i++) {
                    if (i > 0) ((QueryWrapper<?>) wrapper).or();
                    applyConditions((QueryWrapper<?>) wrapper, orList.get(i), collection);
                }
            });
            Map<String, Object> rest = new LinkedHashMap<>(query);
            rest.remove("$or");
            rest.remove("$and");
            applyConditions(w, rest, collection);
        } else if (query.containsKey("$and")) {
            List<Map<String, Object>> andList = (List<Map<String, Object>>) query.get("$and");
            for (Map<String, Object> cond : andList) {
                w.and(wrapper -> applyLogicalOperators((QueryWrapper<?>) wrapper, cond, collection));
            }
            Map<String, Object> rest = new LinkedHashMap<>(query);
            rest.remove("$and");
            rest.remove("$or");
            applyConditions(w, rest, collection);
        } else {
            applyConditions(w, query, collection);
        }
    }

    /**
     * 递归将 MongoDB 风格的查询条件应用到 QueryWrapper
     * 支持: $in, $ne, $gt, $gte, $lt, $lte, $exists, $regex, 嵌套对象, 简单等值
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void applyConditions(QueryWrapper<?> w, Map<String, Object> conditions, String collection) {
        for (Map.Entry<String, Object> entry : conditions.entrySet()) {
            String field = mapFieldName(entry.getKey(), collection);
            Object value = entry.getValue();

            // 递归处理逻辑操作符 $or / $and
            if ("$or".equals(field) || "$and".equals(field)) {
                applyLogicalOperators(w, conditions, collection);
                return;
            }

            if (value instanceof Map) {
                Map<String, Object> ops = (Map<String, Object>) value;
                // 第一个 key 是否是操作符？
                String firstKey = ops.keySet().iterator().next();
                if (firstKey.startsWith("$")) {
                    // MongoDB 操作符
                    for (Map.Entry<String, Object> op : ops.entrySet()) {
                        applyOperator(w, field, op.getKey(), op.getValue());
                    }
                } else {
                    // 嵌套对象: { cat_id: { ... } } 需要特殊处理 — 可能是子对象查询
                    // 实际上前端不会这样用，当作 AND 条件处理
                    for (Map.Entry<String, Object> nested : ops.entrySet()) {
                        String nestedField = field + "." + nested.getKey();
                        w.eq(nestedField, nested.getValue());
                    }
                }
            } else if (value instanceof List && field.startsWith("$")) {
                // 不常见
            } else if (value == null) {
                // null 值用 IS NULL
                w.isNull(field);
            } else {
                // 简单等值
                w.eq(field, value);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void applyOperator(QueryWrapper<?> w, String field, String operator, Object value) {
        switch (operator) {
            case "$in":
                if (value instanceof Collection) {
                    Collection<?> coll = (Collection<?>) value;
                    if (!coll.isEmpty()) {
                        boolean hasNull = false;
                        List<String> nonNullValues = new ArrayList<>();
                        for (Object v : coll) {
                            if (v == null || "null".equals(String.valueOf(v))) {
                                hasNull = true;
                            } else {
                                nonNullValues.add(String.valueOf(v));
                            }
                        }
                        if (hasNull && nonNullValues.isEmpty()) {
                            w.apply(field + " IS NULL");
                        } else if (hasNull) {
                            StringBuilder sb = new StringBuilder("(").append(field).append(" IS NULL OR ").append(field).append(" IN (");
                            int i = 0;
                            for (String v : nonNullValues) { if (i++ > 0) sb.append(","); sb.append("'").append(escapeSql(v)).append("'"); }
                            sb.append("))");
                            w.apply(sb.toString());
                        } else if (!nonNullValues.isEmpty()) {
                            StringBuilder sb = new StringBuilder(field).append(" IN (");
                            int i = 0;
                            for (String v : nonNullValues) { if (i++ > 0) sb.append(","); sb.append("'").append(escapeSql(v)).append("'"); }
                            sb.append(")");
                            w.apply(sb.toString());
                        }
                    }
                }
                break;
            case "$nin":
                if (value instanceof Collection) {
                    Collection<?> coll = (Collection<?>) value;
                    if (!coll.isEmpty()) {
                        StringBuilder sb = new StringBuilder(field).append(" NOT IN (");
                        int i = 0;
                        for (Object v : coll) { if (i++ > 0) sb.append(","); sb.append("'").append(escapeSql(String.valueOf(v))).append("'"); }
                        sb.append(")");
                        w.apply(sb.toString());
                    }
                }
                break;
            case "$ne":
                if (value == null) {
                    w.apply(field + " IS NOT NULL");
                } else {
                    w.apply(field + " <> '" + escapeSql(String.valueOf(value)) + "'");
                }
                break;
            case "$gt":
                w.apply(field + " > '" + escapeSql(String.valueOf(value)) + "'");
                break;
            case "$gte":
                w.apply(field + " >= '" + escapeSql(String.valueOf(value)) + "'");
                break;
            case "$lt":
                w.apply(field + " < '" + escapeSql(String.valueOf(value)) + "'");
                break;
            case "$lte":
                w.apply(field + " <= '" + escapeSql(String.valueOf(value)) + "'");
                break;
            case "$exists":
                if (value instanceof Boolean && (Boolean) value) {
                    w.apply(field + " IS NOT NULL");
                } else {
                    w.apply(field + " IS NULL");
                }
                break;
            case "$regex":
                // 前端可能传 MongoDB 正则语法: (.*xxx.*) 或 .*xxx.* 或 .*a.*|.*b.*
                String regexVal = String.valueOf(value);
                // 统一清理: 去掉 .* 和外围括号，提取纯关键词
                // 处理带括号的 (.*keyword.*)
                regexVal = regexVal.replaceAll("\\(\\.\\*", "").replaceAll("\\.\\*\\)", "");
                // 处理不带括号的 .*keyword.* — 按 | 分割后逐个清理
                if (regexVal.contains("|")) {
                    String[] parts = regexVal.split("\\|");
                    w.and(wrapper -> {
                        for (int ki = 0; ki < parts.length; ki++) {
                            String kw = parts[ki].replaceAll("^\\.\\*|\\.\\*$", "").trim();
                            if (kw.isEmpty()) continue;
                            if (ki > 0) ((QueryWrapper<?>) wrapper).or();
                            ((QueryWrapper<?>) wrapper).apply(field + " LIKE '%" + escapeSql(kw) + "%'");
                        }
                    });
                } else {
                    regexVal = regexVal.replaceAll("^\\.\\*|\\.\\*$", "").trim();
                    if (!regexVal.isEmpty()) {
                        w.apply(field + " LIKE '%" + escapeSql(regexVal) + "%'");
                    }
                }
                break;
            default:
                // 未知操作符，按等值处理
                w.eq(field, value);
        }
    }

    /**
     * 字段名映射：前端 MongoDB key → MySQL 列名
     */
    private String mapFieldName(String key, String collection) {
        if ("_id".equals(key)) {
            if ("setting".equals(collection)) return "setting_key";
            return "cloud_id";
        }
        if ("_openid".equals(key)) return "`_openid`";
        // user 表的列名是 openid（无前缀下划线），其他表是 _openid
        if ("openid".equals(key)) {
            return "user".equals(collection) ? "openid" : "`_openid`";
        }
        if ("_no".equals(key)) return "`_no`";
        // badge 表的 badgeDef 对应列 badge_def_id
        if ("badge".equals(collection) && "badgeDef".equals(key)) return "badge_def_id";
        // QueryWrapper 不做驼峰转换，手动转: catId → cat_id
        return camelToUnderline(key);
    }

    /** 兼容旧调用 */
    private String mapFieldName(String key) {
        return mapFieldName(key, null);
    }

    private String camelToUnderline(String str) {
        if (str == null) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (Character.isUpperCase(c)) {
                sb.append('_').append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 防止 SQL 注入：转义单引号
     */
    private String escapeSql(String val) {
        return val.replace("'", "''").replace("\\", "\\\\");
    }

    /**
     * 按集合设置默认排序
     */
    private void applyDefaultOrder(String collection, QueryWrapper<?> w) {
        switch (collection) {
            case "cat": w.orderByAsc("_no"); break;
            case "photo": w.orderByDesc("mdate"); break;
            case "comment": w.orderByDesc("create_date"); break;
            case "feedback": w.orderByDesc("create_date"); break;
            case "vaccine": w.orderByDesc("vaccine_date"); break;
            case "badge": w.orderByDesc("acquire_time"); break;
            case "rating": w.orderByDesc("create_date"); break;
        }
    }

    @SuppressWarnings("unchecked")
    private List<?> selectList(String collection, QueryWrapper<?> w) {
        switch (collection) {
            case "cat": return catMapper.selectList((QueryWrapper<Cat>) w);
            case "photo": return photoMapper.selectList((QueryWrapper<Photo>) w);
            case "user": return userMapper.selectList((QueryWrapper<User>) w);
            case "comment": return commentMapper.selectList((QueryWrapper<Comment>) w);
            case "feedback": return feedbackMapper.selectList((QueryWrapper<Feedback>) w);
            case "inter": return interMapper.selectList((QueryWrapper<Inter>) w);
            case "badge": return badgeMapper.selectList((QueryWrapper<Badge>) w);
            case "badge_def": return badgeDefMapper.selectList((QueryWrapper<BadgeDef>) w);
            case "badge_rank": return badgeRankMapper.selectList((QueryWrapper<BadgeRank>) w);
            case "rating": return ratingMapper.selectList((QueryWrapper<Rating>) w);
            case "reward": return rewardMapper.selectList((QueryWrapper<Reward>) w);
            case "news": return newsMapper.selectList((QueryWrapper<News>) w);
            case "science": return scienceMapper.selectList((QueryWrapper<Science>) w);
            case "vaccine": return vaccineMapper.selectList((QueryWrapper<Vaccine>) w);
            case "setting":
                List<Setting> settings = settingMapper.selectList((QueryWrapper<Setting>) w);
                return settings.stream().map(this::settingToMap).collect(java.util.stream.Collectors.toList());
            case "photo_rank": return photoRankMapper.selectList((QueryWrapper<PhotoRank>) w);
            default: return Collections.emptyList();
        }
    }

    // ==================== 写操作（占位） ====================

    @SuppressWarnings("unchecked")
    private Object add(String collection, Map<String, Object> params) {
        Map<String, Object> data = extractQuery(params);
        if (data.isEmpty()) {
            data = (Map<String, Object>) params.getOrDefault("data", new LinkedHashMap<>());
        }
        if (data.isEmpty()) return Map.of("ok", false, "msg", "empty data");

        // 生成 cloud_id（如果没有）
        String cloudId = String.valueOf(data.getOrDefault("_id", data.getOrDefault("cloud_id", "")));
        if (cloudId.isEmpty()) {
            cloudId = generateObjectId();
            data.put("cloud_id", cloudId);
        } else {
            data.put("cloud_id", cloudId);
        }
        data.remove("_id");

        // 设置 mdate
        if (!data.containsKey("mdate")) {
            data.put("mdate", LocalDateTime.now().toString());
        }

        // 设置 create_date
        if (!data.containsKey("create_date")) {
            data.put("create_date", LocalDateTime.now().toString());
        }

        // 特殊处理: verified 默认 false
        if ("photo".equals(collection) && !data.containsKey("verified")) {
            data.put("verified", false);
        }

        // 构建 INSERT SQL
        StringBuilder cols = new StringBuilder();
        StringBuilder vals = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (!first) { cols.append(", "); vals.append(", "); }
            first = false;
            cols.append("`").append(mapFieldName(entry.getKey(), collection)).append("`");
            Object v = entry.getValue();
            if (v == null) {
                vals.append("NULL");
            } else if (v instanceof Boolean) {
                vals.append((Boolean) v ? "1" : "0");
            } else if (v instanceof Number) {
                vals.append(v);
            } else {
                String s = String.valueOf(v);
                // JSON 数组/对象保持原样（如 follow_cats, user_info 等 JSON 列）
                if ((s.startsWith("[") && s.endsWith("]")) || (s.startsWith("{") && s.endsWith("}"))) {
                    vals.append("'").append(escapeSql(s)).append("'");
                } else {
                    vals.append("'").append(escapeSql(s)).append("'");
                }
            }
        }
        String sql = "INSERT INTO `" + collection + "` (" + cols + ") VALUES (" + vals + ")";
        jdbcTemplate.update(sql);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("insertedId", cloudId);
        result.put("ok", true);
        return result;
    }

    /**
     * 生成 MongoDB 风格的 ObjectId（24位十六进制字符串）
     */
    private String generateObjectId() {
        long timestamp = System.currentTimeMillis() / 1000;
        int random = new Random().nextInt(0xFFFFFF);
        int counter = new Random().nextInt(0xFFFFFF);
        return String.format("%08x%06x%06x%04x", timestamp, random, counter, 0).substring(0, 24);
    }

    @SuppressWarnings("unchecked")
    private Object update(String collection, Map<String, Object> params) {
        Map<String, Object> data = (Map<String, Object>) params.getOrDefault("data", new LinkedHashMap<>());
        String itemId = String.valueOf(params.getOrDefault("item_id", ""));

        if ("setting".equals(collection)) {
            // setting 表: 按 setting_key 查找并合并更新
            String settingKey = itemId.isEmpty() ? String.valueOf(data.getOrDefault("_id", "")) : itemId;
            if (settingKey.isEmpty()) {
                // 从 query 中提取
                Map<String, Object> q = extractQuery(params);
                settingKey = String.valueOf(q.getOrDefault("_id", q.getOrDefault("setting_key", "")));
            }
            if (settingKey.isEmpty()) return Map.of("ok", false, "msg", "missing setting key");

            Setting setting = settingMapper.selectOne(
                new LambdaQueryWrapper<Setting>().eq(Setting::getSettingKey, settingKey));

            if (setting == null) {
                // 新建
                setting = new Setting();
                setting.setSettingKey(settingKey);
                JSONObject json = new JSONObject();
                json.putAll(data);
                setting.setSettingValue(json.toString());
                setting.setMdate(LocalDateTime.now());
                settingMapper.insert(setting);
            } else {
                // 合并更新: 解析已有 JSON，合并新字段
                JSONObject existing;
                try {
                    existing = JSONUtil.parseObj(setting.getSettingValue());
                } catch (Exception e) {
                    existing = new JSONObject();
                }
                // 只覆盖 data 中提供的字段
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    existing.set(entry.getKey(), entry.getValue());
                }
                setting.setSettingValue(existing.toString());
                setting.setMdate(LocalDateTime.now());
                settingMapper.updateById(setting);
            }
            return Map.of("ok", true, "updated", 1);
        }

        // 其他表: 按 cloud_id (item_id) 更新
        if (itemId.isEmpty()) return Map.of("ok", false, "msg", "missing item_id");
        data.put("mdate", LocalDateTime.now().toString());
        String sql = buildUpdateSql(collection, data);
        String sqlWithWhere = sql + " WHERE cloud_id = '" + escapeSql(itemId) + "'";
        // 对 setting 表特殊处理
        if ("setting".equals(collection)) {
            sqlWithWhere = sql + " WHERE setting_key = '" + escapeSql(itemId) + "'";
        }
        int rows = jdbcTemplate.update(sqlWithWhere);
        return Map.of("ok", true, "updated", rows);
    }

    private String buildUpdateSql(String collection, Map<String, Object> data) {
        StringBuilder sb = new StringBuilder("UPDATE `").append(collection).append("` SET ");
        boolean first = true;
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (!first) sb.append(", ");
            first = false;
            String col = mapFieldName(entry.getKey(), collection);
            Object val = entry.getValue();
            if (val == null) {
                sb.append(col).append(" = NULL");
            } else {
                sb.append(col).append(" = '").append(escapeSql(String.valueOf(val))).append("'");
            }
        }
        return sb.toString();
    }

    private Object delete(String collection, Map<String, Object> query) {
        if (query == null || query.isEmpty()) return Map.of("ok", false, "msg", "empty query");
        // 软删除: 设置 deleted=1
        QueryWrapper<?> w = buildQuery(collection, query, null);
        String sql = "UPDATE `" + collection + "` SET deleted = 1 WHERE " + w.getCustomSqlSegment();
        int rows = jdbcTemplate.update(sql);
        return Map.of("ok", true, "deleted", rows);
    }

    /**
     * curdOp: remove — 按 _id (cloud_id) 删除文档
     */
    @SuppressWarnings("unchecked")
    private Object remove(String collection, Map<String, Object> params) {
        String itemId = String.valueOf(params.getOrDefault("item_id", ""));
        if (itemId.isEmpty()) return Map.of("ok", false, "errMsg", "missing item_id");
        return delete(collection, Map.of("cloud_id", itemId));
    }

    /**
     * curdOp: set — 按 _id (cloud_id) 更新文档 (findOneAndUpdate $set)
     */
    @SuppressWarnings("unchecked")
    private Object set(String collection, Map<String, Object> params) {
        String itemId = String.valueOf(params.getOrDefault("item_id", ""));
        Map<String, Object> data = (Map<String, Object>) params.getOrDefault("data", new LinkedHashMap<>());
        if (itemId.isEmpty() || data.isEmpty()) return Map.of("ok", false);
        data.put("mdate", LocalDateTime.now().toString());
        Map<String, Object> updateParams = new LinkedHashMap<>();
        updateParams.put("data", data);
        updateParams.put("query", Map.of("cloud_id", itemId));
        return update(collection, updateParams);
    }

    /**
     * curdOp: inc — 按 _id (cloud_id) 自增字段 (popularity / like_count)
     */
    @SuppressWarnings("unchecked")
    private Object inc(String collection, Map<String, Object> params) {
        String itemId = String.valueOf(params.getOrDefault("item_id", ""));
        String type = String.valueOf(params.getOrDefault("type", ""));
        if (itemId.isEmpty()) return Map.of("ok", false, "errMsg", "missing item_id");

        String colName;
        if ("pop".equals(type)) colName = "popularity";
        else if ("like".equals(type)) colName = "like_count";
        else return Map.of("ok", false, "errMsg", "unknown inc type: " + type);

        // 使用 UpdateWrapper 实现 SET col = col + 1
        com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<?> uw =
            new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
        uw.eq(mapFieldName("_id"), itemId);
        uw.setSql(colName + " = " + colName + " + 1");
        switch (collection) {
            case "cat": catMapper.update(null, (com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Cat>) uw); break;
            case "photo": photoMapper.update(null, (com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Photo>) uw); break;
            case "comment": commentMapper.update(null, (com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Comment>) uw); break;
            default: return Map.of("ok", false, "errMsg", "unsupported collection for inc: " + collection);
        }
        return Map.of("ok", true);
    }

    /**
     * 简单的 MongoDB aggregate → SQL 转换
     * 支持: $match, $addFields($substr), $sort, $skip, $limit
     */
    @SuppressWarnings("unchecked")
    private Object aggregate(String collection, Map<String, Object> params) {
        List<Map<String, Object>> pipeline;
        Object raw = params.getOrDefault("query", params.get("where"));
        if (raw instanceof List) {
            pipeline = (List<Map<String, Object>>) raw;
        } else {
            return Collections.emptyList();
        }

        QueryWrapper<?> w = new QueryWrapper<>();
        long groupSkip = 0, groupLimit = 20;
        // 记录 $addFields 计算字段名 → SQL 表达式
        Map<String, String> computedFields = new LinkedHashMap<>();
        // 收集 ORDER BY 子句（格式："field ASC" 或 "(expr) DESC"）
        List<String> orderClauses = new ArrayList<>();

        for (Map<String, Object> stage : pipeline) {
            if (stage.containsKey("$match")) {
                applyConditions(w, (Map<String, Object>) stage.get("$match"), collection);
            } else if (stage.containsKey("$addFields")) {
                Map<String, Object> addFields = (Map<String, Object>) stage.get("$addFields");
                for (Map.Entry<String, Object> e : addFields.entrySet()) {
                    String expr = mongoExprToSql(e.getValue());
                    if (expr != null) computedFields.put(e.getKey(), expr);
                }
            } else if (stage.containsKey("$sort")) {
                Map<String, Object> sort = (Map<String, Object>) stage.get("$sort");
                for (Map.Entry<String, Object> e : sort.entrySet()) {
                    String field = e.getKey();
                    int dir = Integer.parseInt(String.valueOf(e.getValue()));
                    String dirStr = dir == 1 ? "ASC" : "DESC";
                    if (computedFields.containsKey(field)) {
                        orderClauses.add("(" + computedFields.get(field) + ") " + dirStr);
                    } else {
                        orderClauses.add(mapFieldName(field) + " " + dirStr);
                    }
                }
            } else if (stage.containsKey("$skip")) {
                groupSkip = Long.parseLong(String.valueOf(stage.get("$skip")));
            } else if (stage.containsKey("$limit")) {
                groupLimit = Long.parseLong(String.valueOf(stage.get("$limit")));
            }
        }

        // 如果 pipeline 中没有 $sort，使用默认排序
        if (orderClauses.isEmpty()) {
            String def = defaultOrderClause(collection);
            if (def != null) orderClauses.add(def);
        }

        // 拼装 ORDER BY + LIMIT
        String suffix = "";
        if (!orderClauses.isEmpty()) {
            suffix = "ORDER BY " + String.join(", ", orderClauses);
        }
        suffix += " LIMIT " + groupSkip + ", " + groupLimit;
        w.last(suffix.trim());
        return selectList(collection, w);
    }

    /**
     * 获取集合的默认排序子句，如 "mdate DESC"
     */
    private String defaultOrderClause(String collection) {
        switch (collection) {
            case "cat": return "_no ASC";
            case "photo": return "mdate DESC";
            case "comment": return "create_date DESC";
            case "feedback": return "create_date DESC";
            case "vaccine": return "vaccine_date DESC";
            case "badge": return "acquire_time DESC";
            case "rating": return "create_date DESC";
            default: return null;
        }
    }

    /**
     * 将 MongoDB 聚合表达式转为 SQL 片段
     * 目前支持: $substr → SUBSTRING
     */
    @SuppressWarnings("unchecked")
    private String mongoExprToSql(Object expr) {
        if (!(expr instanceof Map)) return null;
        Map<String, Object> m = (Map<String, Object>) expr;
        if (m.containsKey("$substr")) {
            // "$substr": ["$field", start, length]
            // MongoDB 0-indexed → SQL 1-indexed
            List<Object> args = (List<Object>) m.get("$substr");
            String colRef = String.valueOf(args.get(0));
            if (colRef.startsWith("$")) colRef = mapFieldName(colRef.substring(1));
            int start = Integer.parseInt(String.valueOf(args.get(1)));
            int len = Integer.parseInt(String.valueOf(args.get(2)));
            return "SUBSTRING(" + colRef + ", " + (start + 1) + ", " + len + ")";
        }
        return null;
    }
}
