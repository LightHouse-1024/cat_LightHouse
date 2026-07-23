package light.house.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import light.house.basic.entity.Cat;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CatMapper extends BaseMapper<Cat> {}
