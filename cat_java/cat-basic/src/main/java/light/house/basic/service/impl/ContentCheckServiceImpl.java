package light.house.basic.service.impl;

import light.house.basic.service.ContentCheckService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
public class ContentCheckServiceImpl implements ContentCheckService {

    @Override
    public Map<String, Object> checkContent(Map<String, Object> params) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("errcode", 0);
        result.put("errCode", 0);
        Map<String, Object> checkResult = new LinkedHashMap<>();
        checkResult.put("label", 100);
        result.put("result", checkResult);
        return result;
    }
}
