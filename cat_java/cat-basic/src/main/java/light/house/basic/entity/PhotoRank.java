package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRawValue;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("photo_rank")
public class PhotoRank {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    @JsonRawValue
    private String stat;
    private LocalDateTime mdate;
}
