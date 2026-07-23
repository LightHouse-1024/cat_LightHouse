package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRawValue;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("cat")
public class Cat {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    @TableField("_no")
    @JsonProperty("_no")
    private String no;

    private String name;
    private String nickname;
    private String campus;
    private String area;
    private String birthday;
    private String gender;
    private String colour;
    private String characteristics;
    private String habit;
    private String tutorial;
    private Integer popularity;
    private Integer adopt;
    private Integer sterilized;

    private Integer missing;

    private Integer toStar;
    private Integer photoCountBest;
    private Integer photoCountTotal;

    @TableField("follow_count")
    private Integer followCount;

    @JsonRawValue
    private String relations;
    @JsonRawValue
    private String rating;
    private String mpcode;
    private LocalDateTime mphoto;
    private LocalDateTime mdate;

    @TableLogic
    private Integer deleted;
}
