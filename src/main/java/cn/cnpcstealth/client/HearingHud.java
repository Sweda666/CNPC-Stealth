package cn.cnpcstealth.client;
import java.util.UUID;
import cn.cnpcstealth.network.StatePacket;
import static cn.cnpcstealth.config.HearingSettings.Option.*;
/** Policy shared by the screen marker and its tests. */
public final class HearingHud {
 private HearingHud(){}
 public static boolean visible(StatePacket state,UUID viewer){
  return state.hearing.flag(Enabled)&&state.hearing.flag(ShowIcon)&&state.hearingStage>=0
   &&(!state.hearing.flag(RelatedPlayersOnly)||viewer!=null&&viewer.toString().equals(state.hearingSource));
 }
}
