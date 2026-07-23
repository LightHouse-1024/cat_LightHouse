package light.house.basic.service.impl;

import light.house.basic.dao.mapper.CatMapper;
import light.house.basic.service.MpCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class MpCodeServiceImpl implements MpCodeService {

    private final CatMapper catMapper;

    @Override
    public Object getMpCode(Map<String, Object> params) {
        String catId = String.valueOf(params.getOrDefault("_id", ""));
        return "https://your-cdn.example.com/mpcode/" + catId + ".png";
    }
}
