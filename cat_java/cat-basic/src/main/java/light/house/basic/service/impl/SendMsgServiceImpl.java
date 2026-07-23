package light.house.basic.service.impl;

import light.house.basic.service.SendMsgService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
public class SendMsgServiceImpl implements SendMsgService {

    @Override
    public Map<String, Object> sendMsgV2(Map<String, Object> params) {
        String touser = String.valueOf(params.getOrDefault("touser", ""));
        String templateId = String.valueOf(params.getOrDefault("templateId", ""));
        log.info("发送订阅消息: touser={}, templateId={}", touser, templateId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("errCode", 0);
        return result;
    }
}
