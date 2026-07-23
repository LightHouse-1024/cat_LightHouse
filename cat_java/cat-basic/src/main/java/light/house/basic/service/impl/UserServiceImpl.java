package light.house.basic.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import light.house.basic.config.JwtUtil;
import light.house.basic.dao.mapper.CatMapper;
import light.house.basic.dao.mapper.UserMapper;
import light.house.basic.entity.Cat;
import light.house.basic.entity.User;
import light.house.basic.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final CatMapper catMapper;
    private final JwtUtil jwtUtil;

    @Value("${wechat.appid:}")
    private String appid;

    @Value("${wechat.secret:}")
    private String secret;

    @Override
    public Map<String, String> login(String code) {
        // 调用微信 jscode2session 接口获取真实 openid
        String url = String.format(
            "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
            appid, secret, code);

        String resp = HttpUtil.get(url);
        JSONObject json = JSONUtil.parseObj(resp);
        log.info("微信登录响应: {}", resp);

        String openid = json.getStr("openid");
        if (openid == null || openid.isEmpty()) {
            String errMsg = json.getStr("errmsg");
            throw new RuntimeException("微信登录失败: " + (errMsg != null ? errMsg : "未知错误"));
        }

        User user = getUserByOpenid(openid);
        if (user == null) {
            user = new User();
            user.setCloudId(UUID.randomUUID().toString().replace("-", "").substring(0, 19));
            user.setOpenid(openid);
            user.setRole(0);
            // 首个用户自动成为超级管理员
            Long userCount = userMapper.selectCount(null);
            user.setManager(userCount == 0 ? 99 : 0);
            user.setMdate(LocalDateTime.now());
            userMapper.insert(user);
        }

        String token = jwtUtil.generateToken(openid);
        Map<String, String> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("openid", openid);
        return result;
    }

    @Override
    public Map<String, Object> getUserInfo(String openid) {
        User user = getUserByOpenid(openid);
        if (user == null) {
            // 查询接口：用户不存在时返回 null，不自动创建
            return null;
        }
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("openid", user.getOpenid());
        info.put("oAuthUserId", user.getCloudId());
        info.put("_id", user.getCloudId());
        info.put("role", user.getRole());
        info.put("manager", user.getManager());
        // followCats: JSON 字符串 → 解析为数组
        if (StrUtil.isNotBlank(user.getFollowCats())) {
            try { info.put("followCats", JSONUtil.toList(JSONUtil.parseArray(user.getFollowCats()), String.class)); } catch (Exception ignored) { info.put("followCats", new ArrayList<>()); }
        } else {
            info.put("followCats", new ArrayList<>());
        }
        if (StrUtil.isNotBlank(user.getUserInfo())) {
            try { info.put("userInfo", JSONUtil.parseObj(user.getUserInfo())); } catch (Exception e) { info.put("userInfo", user.getUserInfo()); }
        }
        return info;
    }

    @Override
    public User getUserByOpenid(String openid) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getOpenid, openid));
    }

    @Override
    public void updateUser(String openid, Map<String, Object> userData) {
        User user = getUserByOpenid(openid);
        if (user == null) throw new RuntimeException("用户不存在");
        if (userData.containsKey("userInfo")) user.setUserInfo(JSONUtil.toJsonStr(userData.get("userInfo")));
        user.setMdate(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public void updateRole(String openid, int role) {
        User user = getUserByOpenid(openid);
        if (user == null) throw new RuntimeException("用户不存在");
        user.setRole(role);
        user.setMdate(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void updateFollowCats(String openid, String updateCmd, String catId) {
        User user = getUserByOpenid(openid);
        if (user == null) throw new RuntimeException("用户不存在");
        List<String> followCats = new ArrayList<>();
        if (StrUtil.isNotBlank(user.getFollowCats())) {
            try { followCats = JSONUtil.toList(JSONUtil.parseArray(user.getFollowCats()), String.class); } catch (Exception ignored) {}
        }
        if ("add".equals(updateCmd)) {
            if (!followCats.contains(catId)) followCats.add(catId);
            // 同步更新 cat.follow_count +1
            Cat cat = catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, catId));
            if (cat != null) {
                cat.setFollowCount(cat.getFollowCount() != null ? cat.getFollowCount() + 1 : 1);
                catMapper.updateById(cat);
            }
        } else if ("del".equals(updateCmd)) {
            followCats.remove(catId);
            // 同步更新 cat.follow_count -1
            Cat cat = catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, catId));
            if (cat != null && cat.getFollowCount() != null && cat.getFollowCount() > 0) {
                cat.setFollowCount(cat.getFollowCount() - 1);
                catMapper.updateById(cat);
            }
        }
        user.setFollowCats(JSONUtil.toJsonStr(followCats));
        userMapper.updateById(user);
    }

    @Override
    public Map<String, Object> getUserStats(String openid) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("openid", openid);
        return stats;
    }
}
