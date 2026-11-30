class AppWords {
  final String language;
  const AppWords(this.language);
  bool get isSinhala => language == 'si';
  String call(String key, [Map<String, Object> values = const {}]) {
    final pair = phrases[key];
    var text = pair == null ? key : pair[isSinhala ? 1 : 0];
    for (final entry in values.entries) {
      text = text.replaceAll('{${entry.key}}', entry.value.toString());
    }
    return text;
  }

  static const phrases = <String, List<String>>{
    'mapOverview': ['Show all hotspot zones', 'අනතුරු කලාප ඔක්කොම බලන්න'],
    'mapRecentTrips': ['Show recent routes', 'මෑත ගමන් මාර්ග බලන්න'],
    'drivingCoverage': [
      'Scored {observed} of {total}',
      'ලකුණු ගණන් කළ කාලය {observed} / {total}',
    ],
    'fatigueNoCoverage': [
      'Fatigue coverage unavailable',
      'නිදිමත පරීක්ෂාවට දත්ත ලැබුණේ නැහැ',
    ],
    'eventPhoneMovement': ['Phone movement', 'ෆෝන් එකේ චලනය'],
    'topSpeed': ["Top speed", "වැඩිම වේගය"],
    'averageSpeed': ["Average speed", "සාමාන්‍ය වේගය"],
    'minimumSpeed': ["Lowest moving speed", "අඩුම ගමන් වේගය"],
    'motionForce': ["Movement force", "හදිසි චලනය"],
    'eyesAvailable': ["Eye checks on", "ඇස් පරීක්ෂා කරනවා"],
    'eyesUnavailable': ["Eye checks unavailable", "ඇස් පරීක්ෂා කරන්න බැහැ"],
    'patternsOn': ["Driving patterns on", "ගමන් රටාව බලනවා"],
    'patternsLimited': ["Driving checks limited", "ගමන් පරීක්ෂා සීමිතයි"],
    'fallbackDrivingBody': [
      "Eye checks pause when the phone is covered or your face stays out of view. Driving-pattern and break reminders continue when reliable movement or location readings are available. They cannot confirm that you are sleepy.",
      "ෆෝන් එක වැහිලා හෝ මුහුණ පෙනෙන්නේ නැත්නම් ඇස් පරීක්ෂාවට විරාමයක් දෙනවා. ගමනේ වෙනස්කම් බලලා විවේකයක් ගන්න මතක් කරනවා. ඒකෙන් නිදිමත තියෙන බව ස්ථිරව කියන්න බැහැ.",
    ],
    'cameraCovered': [
      "Eye checks paused — phone covered",
      "ෆෝන් එක වැහිලා — ඇස් පරීක්ෂාව නවත්තලා",
    ],
    'cameraFacePaused': [
      "Face not visible — eye checks resting",
      "මුහුණ පේන්නේ නැහැ — ඇස් පරීක්ෂාවට විරාමයක්",
    ],
    'speedEstimatedHint': [
      "Speed is estimated from location changes. Weak readings are excluded; speed can be unavailable indoors or under cover.",
      "වේගය ස්ථාන වෙනස්වීම් අනුව ඇස්තමේන්තු කරනවා. විශ්වාස නැති දත්ත ගන්නේ නැහැ. ගොඩනැගිලි ඇතුළේ හෝ ආවරණ යට වේගය නොපෙනෙන්න පුළුවන්.",
    ],
    'speedQualityHint': [
      "Weak or old GPS readings are excluded. Movement force removes gravity, so a still phone should be close to 0 g.",
      "පරණ හෝ විශ්වාස නැති GPS දත්ත ගන්නේ නැහැ. චලන අගයෙන් ගුරුත්වාකර්ෂණය ඉවත් කරන නිසා ෆෝන් එක නිශ්චලව තියෙද්දී 0 g ආසන්නව පෙන්වයි.",
    ],
    'tripSpeedHint': [
      "Minimum excludes stops and speeds below 3 km/h. Average uses recorded distance over the full trip, including stops. GPS gaps can leave distance and speed statistics incomplete. A dash means no usable reading was saved.",
      "අඩුම වේගයට නැවතුම් සහ පැයට කි.මී. 3ට අඩු වේග ගන්නේ නැහැ. සාමාන්‍ය වේගය මුළු ගමන් කාලයෙන් ගණන් කරනවා; නැවතුම් ඒකට ඇතුළත්. GPS නැති වුණ තැන්වල දත්ත අඩු වෙන්න පුළුවන්. ඉරක් පේන්නේ භාවිත කළ හැකි අගයක් නැති විටයි.",
    ],
    'sensorCoverage': ["Your phone’s checks", "ෆෝන් එකේ වැඩ කරන පරීක්ෂා"],
    'sensorCoverageHint': [
      "Motion sensors support impact checks and help separate phone handling from driving. GPS supplies speed and turning changes; camera supplies eye and head cues. Missing sensors reduce coverage. Motion alone cannot measure eye closure, sleep or a lane change.",
      "චලන සංවේදකවලින් ගැටීම් සහ ෆෝන් එක අතට ගන්න වෙනස්කම් බලනවා. GPS එකෙන් වේගය හා හැරීම් බලනවා. කැමරාවෙන් ඇස් සහ හිසේ චලනය බලනවා. සංවේදකයක් නැත්නම් සමහර පරීක්ෂා සීමා වෙනවා. චලනයෙන් විතරක් ඇස් වැහිලාද, නිදිමතද කියලා තහවුරු කරන්න බැහැ.",
    ],
    'sensorHelp': [
      "What happens if a sensor is missing?",
      "ෆෝන් එකේ සංවේදකයක් නැත්නම් මොකද වෙන්නේ?",
    ],
    'sensorListening': [
      "Available · readings received",
      "තියෙනවා · දත්ත ලැබුණා",
    ],
    'sensorWaiting': [
      "Available · waiting for a reading",
      "තියෙනවා · දත්ත ලැබෙනකල් ඉන්නවා",
    ],
    'sensorStartHint': [
      "Turn on checks to see which sensors your phone provides.",
      "ෆෝන් එකේ සංවේදක බලන්න ආරක්ෂක පරීක්ෂා පටන් ගන්න.",
    ],
    'sensor_accelerometer': [
      "Movement / impact sensor",
      "චලන හා ගැටීම් සංවේදකය",
    ],
    'sensor_linearAcceleration': [
      "Gravity-free movement",
      "ගුරුත්වාකර්ෂණය ඉවත් කළ චලනය",
    ],
    'sensor_gravity': ["Gravity sensor", "ගුරුත්වාකර්ෂණ සංවේදකය"],
    'sensor_gyroscope': ["Rotation sensor", "භ්‍රමණ සංවේදකය"],
    'sensor_rotation': ["Phone orientation", "ෆෝන් එක හැරී ඇති දිශාව"],
    'sensor_magnetometer': [
      "Magnetic direction sensor",
      "දිශාව සොයන චුම්බක සංවේදකය",
    ],
    'sensor_proximity': ["Cover / proximity sensor", "ආවරණය හඳුනාගන්න සංවේදකය"],
    'sensor_light': ["Light sensor", "ආලෝක සංවේදකය"],
    'fallback_accelerometer': [
      "Unavailable · GPS and sound can support reduced crash checks. Impact force cannot be measured.",
      "නැහැ · GPS හා හඬ දත්තෙන් සීමිත අනතුරු පරීක්ෂා කරනවා. ගැටීමේ බලය මනින්න බැහැ.",
    ],
    'fallback_linearAcceleration': [
      "Unavailable · subtract gravity from the movement sensor instead.",
      "නැහැ · චලන සංවේදකයේ දත්තෙන් ගුරුත්වාකර්ෂණය ඉවත් කරනවා.",
    ],
    'fallback_gravity': [
      "Unavailable · use a filtered movement estimate.",
      "නැහැ · චලන දත්ත පෙරහන් කරලා ගුරුත්වාකර්ෂණය ඇස්තමේන්තු කරනවා.",
    ],
    'fallback_gyroscope': [
      "Unavailable · use GPS heading and phone-orientation changes where available.",
      "නැහැ · GPS දිශාව හා ෆෝන් එකේ පිහිටීමෙන් හැරීම් බලනවා.",
    ],
    'fallback_rotation': [
      "Unavailable · use movement and magnetic readings where available.",
      "නැහැ · ලැබෙන චලන හා චුම්බක දත්ත භාවිත කරනවා.",
    ],
    'fallback_magnetometer': [
      "Unavailable · use rotation sensing or GPS direction.",
      "නැහැ · භ්‍රමණ සංවේදකය හෝ GPS දිශාව භාවිත කරනවා.",
    ],
    'fallback_proximity': [
      "Unavailable · rest eye checks after repeated missing-face results; check again occasionally.",
      "නැහැ · මුහුණ දිගටම නොපෙනුණොත් ඇස් පරීක්ෂාවට විරාමයක් දීලා ඉඳහිට නැවත බලනවා.",
    ],
    'fallback_light': [
      "Unavailable · use face visibility and cover sensing; darkness alone never means a pocket.",
      "නැහැ · මුහුණ පෙනෙනවාද සහ ෆෝන් එක වැහිලාද කියලා බලනවා. අඳුර නිසා විතරක් සාක්කුවේ කියලා හිතන්නේ නැහැ.",
    ],
    'warningDrivingBreak': [
      "Repeated driving changes were noticed. Stop safely for a break.",
      "ගමනේ හදිසි වෙනස්කම් කිහිපයක් දැක්කා. පරිස්සමට නවත්තලා විවේකයක් ගන්න.",
    ],
    'warningTimeBreak': [
      "You have been driving for a while. Stop safely for a break.",
      "දැන් ගොඩක් වෙලා වාහනය පදවලා. පරිස්සමට නවත්තලා විවේකයක් ගන්න.",
    ],
    'eventBreak': ["Break reminder", "විවේකයක් ගන්න මතක් කිරීම"],
    'noRoute': ['No route was saved', 'මේ ගමනේ මාර්ගය සටහන් වෙලා නැහැ'],
    'headAvailable': ["Head movement visible", "හිසේ චලනය පේනවා"],
    'headUnavailable': ["Head movement unavailable", "හිසේ චලනය පැහැදිලි නැහැ"],
    'headPhase_waiting': [
      "Waiting for a usable head position",
      "හිසේ පිහිටීම පැහැදිලිව පේනකල් ඉන්නවා",
    ],
    'headPhase_phone_moving': [
      "Hold the phone steadier; head checks are less reliable while it moves.",
      "ෆෝන් එක ටිකක් නිශ්චලව තියාගන්න. ඒක හෙල්ලෙනකොට හිසේ චලනය හරියට බලන්න අමාරුයි.",
    ],
    'headPhase_face_forward': [
      "Face forward briefly to learn your usual position.",
      "සාමාන්‍ය පිහිටීම ඉගෙනගන්න මොහොතක් කෙළින් බලන්න.",
    ],
    'headPhase_learning': [
      "Learning your usual head position…",
      "හිස සාමාන්‍යයෙන් තියෙන විදිහ ඉගෙනගන්නවා…",
    ],
    'headPhase_ready': ["Head check ready", "හිසේ චලනය බලන්න සූදානම්"],
    'headPhase_looking_away': [
      "Looking to the side — brief road checks are allowed.",
      "පැත්තකට බලනවා — පාර බලන්න කරන කෙටි බැලීම්වලට දඬුවම් නැහැ.",
    ],
    'headPhase_drooping': [
      "Head is below or tilted from your usual position.",
      "හිස සාමාන්‍ය තැනට වඩා පහළට හෝ පැත්තට ඇල වෙලා.",
    ],
    'poseLowerConfidence': [
      "Head position is estimated from the upper body. Confidence is lower; this does not confirm sleep.",
      "හිසේ පිහිටීම ඇස්තමේන්තු කරන්නේ උඩුකය බලලා. විශ්වාසය අඩුයි; මේකෙන් නිදිමත තහවුරු වෙන්නේ නැහැ.",
    ],
    'tooDark': [
      "Too little image detail. Eye or head tracking cannot be guaranteed in a black silhouette.",
      "රූපයේ විස්තර මදි. කළු ඡායාවක් වගේ පෙනෙද්දී ඇස් හෝ හිස හරියට බලන්න බැරි වෙන්න පුළුවන්.",
    ],
    'recalibrateHead': [
      "Learn my head position again",
      "හිසේ පිහිටීම ආයෙත් ඉගෙනගන්න",
    ],
    'scoreInsufficient': [
      "Not enough coverage to score this trip",
      "ගමනට ලකුණු දෙන්න දත්ත මදි",
    ],
    'scoreProvisional': ["Provisional driving score", "තාවකාලික ගමන් ලකුණු"],
    'scoreLegacy': [
      "Older trip — current scoring unavailable",
      "පරණ ගමනක් — අලුත් ලකුණු ක්‍රමයට දත්ත මදි",
    ],
    'fairScoreHint': [
      "Your driving score reflects repeated unsafe patterns backed by reliable readings. Fatigue checks are shown separately.",
      "විශ්වාස කළ හැකි දත්තවලින් නැවත නැවත පෙනෙන අවදානම් රිය පැදවීමේ රටා අනුව ලකුණු දෙනවා. නිදිමත පරීක්ෂාව වෙනම පෙන්නනවා.",
    ],
    'safetyCategory': ["Safety signals", "ආරක්ෂාවට අදාළ ලකුණු"],
    'smoothnessCategory': ["Smoothness", "ගමනේ සුමට බව"],
    'scoreCounted': [
      "Patterns affecting this score: {count}",
      "ලකුණු වෙනස් කළ රටා: {count}",
    ],
    'scoreReviewed': [
      "Events marked normal: {count}",
      "සාමාන්‍යයි කියලා ලකුණු කළ සිදුවීම්: {count}",
    ],
    'scoreCalibrationHint': [
      "Vehicle profiles are initial settings. Scores stay provisional until normal-trip calibration and validation are completed. Deductions account for distance and usable monitoring time.",
      "වාහන අනුව තියෙන්නේ මුල් සැකසුම්. සැබෑ සාමාන්‍ය ගමන්වලින් සකස් කරලා තහවුරු කරනකල් ලකුණු තාවකාලිකයි. දුර සහ භාවිත කළ හැකි පරීක්ෂා කාලයත් ගණන් ගන්නවා.",
    ],
    'eventReviewedNormal': [
      "Marked normal · original record retained",
      "සාමාන්‍යයි ලෙස ලකුණු කළා · මුල් සටහන තියෙනවා",
    ],
    'eventAffectsScore': [
      "Used to check for repeated unsafe driving",
      "අවදානම් රිය පැදවීම් නැවත සිදුවෙනවද බලන්න මේක ගණන් ගන්නවා",
    ],
    'eventNoPenalty': [
      "Recorded for context · no score penalty",
      "තොරතුරක් විදිහට සටහන් කළා · ලකුණු අඩු කරන්නේ නැහැ",
    ],
    'reviewEvent': ["Review this event", "සිදුවීම බලන්න"],
    'markNormal': ["This was normal driving", "මේක සාමාන්‍ය රිය පැදවීමක්"],
    'restoreEvent': [
      "Restore original classification",
      "මුල් වර්ගීකරණයට ආපහු යන්න",
    ],
    'contactIncomplete': [
      "Emergency contact setup incomplete",
      "හදිසි අංකය තවම සකස් කරලා නැහැ",
    ],
    'contactIncompleteHint': [
      "Save your emergency contact in Your details and allow SMS/calls. Until then, an emergency sounds the alarm but cannot contact that person.",
      "ඔබේ තොරතුරුවල හදිසි අංකය සුරකින්න. SMS හා ඇමතුම් අවසරත් දෙන්න. එතකල් හදිසියකදී ඇලාරම් එක ඇහුණත් ඒ කෙනාව අමතන්න බැහැ.",
    ],
    'alarmMuted': ["Alarm volume is muted", "ඇලාරම් හඬ නවත්වලා"],
    'alarmMutedHint': [
      "Open Settings and raise the alarm volume. Music volume does not control the emergency siren.",
      "සැකසුම්වලින් ඇලාරම් හඬ වැඩි කරන්න. සංගීත හඬෙන් හදිසි ඇලාරම් එක පාලනය වෙන්නේ නැහැ.",
    ],
    'alarmVolume': ["Phone alarm volume", "ෆෝන් එකේ ඇලාරම් හඬ"],
    'alarmStreamHint': [
      "The siren and speech use alarm audio. Test with media muted. Your phone’s alarm volume, Do Not Disturb and audio routing can still affect what you hear.",
      "සයිරන් එකත් හඬ දැනුම්දීම්ත් ඇලාරම් හඬ භාවිත කරනවා. සංගීත හඬ නවත්තලා පරීක්ෂා කරන්න. ෆෝන් එකේ ඇලාරම් හඬ, බාධා නොකරන්න සැකසුම් සහ හඬ යන උපකරණයත් බලපාන්න පුළුවන්.",
    ],
    'smsQueuedCallIn': [
      "Emergency SMS queued. Respond within {seconds}s to stop the call.",
      "හදිසි SMS පෝලිමට එක් කළා. ඇමතුම නවත්තන්න තත්පර {seconds}ක් ඇතුළත ප්‍රතිචාර දෙන්න.",
    ],
    'smsCannotRecall': [
      "Already submitted messages cannot be recalled. This stops pending retries and calling.",
      "දැනටමත් යවන්න බාරදුන් පණිවිඩ ආපහු ගන්න බැහැ. ඉතිරි නැවත උත්සාහ කිරීම් හා ඇමතුම නවත්වන්න පුළුවන්.",
    ],
    'callRequested': [
      "Call requested — connection is not verified",
      "ඇමතුම ඉල්ලුවා — සම්බන්ධ වුණාද තහවුරු නැහැ",
    ],
    'dispatchStatus': ["Emergency delivery status", "හදිසි පණිවිඩ තත්ත්වය"],
    'sms_queued': ["Queued", "පෝලිමේ"],
    'sms_sending': [
      "Waiting for phone submission result",
      "ෆෝන් එකෙන් ප්‍රතිඵලය ලැබෙනකල්",
    ],
    'sms_retry_wait': ["Waiting to retry", "නැවත උත්සාහ කරන්න බලා ඉන්නවා"],
    'sms_sent_delivery_unknown': [
      "Sent by phone · delivery unknown",
      "ෆෝන් එකෙන් යැවුණා · ලැබුණාද තහවුරු නැහැ",
    ],
    'sms_delivered': ["Delivery confirmed", "ලැබුණු බව තහවුරුයි"],
    'sms_failed': ["Sending failed", "යැවීම අසාර්ථකයි"],
    'sms_partially_sent': [
      "Only some message parts sent",
      "පණිවිඩයේ කොටස් කිහිපයක් විතරයි යැවුණේ",
    ],
    'sms_submission_unknown': [
      "Sending result unknown · not retried to avoid duplicates",
      "යැවුණාද තහවුරු නැහැ · දෙවරක් යැවීම වළක්වන්න නැවත යවන්නේ නැහැ",
    ],
    'sms_permission_missing': ["SMS permission needed", "SMS අවසරය අවශ්‍යයි"],
    'sms_cancelled': ["Pending message cancelled", "ඉතිරි පණිවිඩය අවලංගු කළා"],
    'eventHead': ["Head movement observed", "හිසේ චලනයක් දැක්කා"],
    'eventBump': ["Road or phone jolt", "පාරේ හෝ ෆෝන් එකේ ගැස්සීමක්"],
    'eventPattern': [
      "Repeated extreme driving pattern",
      "නැවත නැවත වුණු දැඩි ගමන් රටාවක්",
    ],
    'warningHead': [
      "Repeated head movement. Stay alert and rest if tired.",
      "හිස නැවත නැවත පහළට යනවා. අවධානයෙන් ඉන්න; නිදිමත නම් නවත්තලා විවේක ගන්න.",
    ],
    'noDeliveryRecords': [
      'No emergency messages recorded yet',
      'තවම හදිසි පණිවිඩ සටහන් නැහැ',
    ],
    'headPhase_looking_up': [
      'Looking upward — no fatigue penalty',
      'ඉහළට බලනවා — නිදිමත කියලා ලකුණු අඩු කරන්නේ නැහැ',
    ],
    'callBlocked': [
      'The phone blocked the call. Check SMS delivery status.',
      'ෆෝන් එක ඇමතුම අවහිර කළා. SMS තත්ත්වය බලන්න.',
    ],
    'loading': ['Getting ready…', 'සූදානම් වෙමින්…'],
    'chooseLanguage': ['Choose your language', 'ඔබේ භාෂාව තෝරන්න'],
    'chooseHint': [
      "You can change this later in Settings.",
      "මේක පස්සේ සැකසුම්වලින් වෙනස් කරන්න පුළුවන්.",
    ],
    'continue': ['Continue', 'ඉදිරියට'],
    'welcome': ["A calmer, safer drive", "පරිස්සමට ගමන යන්න"],
    'welcomeBody': [
      "DriveSense checks for signs of tiredness and possible crashes. Your trips stay on this phone.",
      "DriveSense නිදිමත සහ අනතුරක ලකුණු බලනවා. ගමන් විස්තර ෆෝන් එකේම තියෙනවා.",
    ],
    'vehicleQuestion': ["What do you drive?", "ඔයා පදවන්නේ මොකක්ද?"],
    'motorcycle': ["Motorcycle", "බයික් එකක්"],
    'threeWheeler': ["Three-wheeler", "ත්‍රීවීල් එකක්"],
    'setupPermissions': [
      "Allow the safety checks",
      "ආරක්ෂක පරීක්ෂාවලට අවසර දෙන්න",
    ],
    'setupPermissionsBody': [
      "Location records trips. The camera checks your eyes. The microphone checks sudden impact sounds. No photos, video or audio recordings are saved.",
      "GPS එකෙන් ගමන සටහන් කරනවා. කැමරාවෙන් ඇස් හා හිසේ චලනය බලනවා. මයික් එකෙන් ගැටීම් හඬ බලනවා. ඡායාරූප, වීඩියෝ හෝ හඬ පටිගත කරලා තියාගන්නේ නැහැ.",
    ],
    'allowAndCheck': ['Allow & check camera', 'අවසර දී කැමරාව බලන්න'],
    'skipCamera': [
      "Continue without camera for now",
      "දැනට කැමරාව නැතුව ඉදිරියට යන්න",
    ],
    'drive': ['Drive', 'ගමන'],
    'trips': ['Trips', 'ගමන්'],
    'map': ['Map', 'සිතියම'],
    'settings': ['Settings', 'සැකසුම්'],
    'goodToGo': ['Ready for your next trip', 'ඊළඟ ගමනට සූදානම්'],
    'duringTrip': ["Your trip is being recorded", "ගමන සටහන් කරනවා"],
    'checksOff': ["Safety checks are off", "ආරක්ෂක පරීක්ෂා නවත්වලා"],
    'autoHint': [
      "Trips start automatically while safety checks are on.",
      "පරීක්ෂා ක්‍රියාත්මක වෙද්දී ගමන පටන් ගත්තම ඉබේම සටහන් වෙනවා.",
    ],
    'startHint': [
      "Turn checks on before you set off.",
      "ගමන යන්න කලින් ආරක්ෂක පරීක්ෂා පටන් ගන්න.",
    ],
    'speed': ["Current speed", "දැන් යන වේගය"],
    'speedUnavailable': [
      "Waiting for your location",
      "වේගය බලන්න GPS දත්ත ලැබෙනකල් ඉන්නවා",
    ],
    'preciseLocationNeeded': [
      "Allow precise location in phone settings to track speed and trips.",
      "වේගයයි ගමනයි සටහන් කරන්න ෆෝන් සැකසුම්වල නිවැරදි ස්ථානයට අවසර දෙන්න.",
    ],
    'locationDisabled': [
      "Turn on location in your phone settings.",
      "ෆෝන් සැකසුම්වල Location ක්‍රියාත්මක කරන්න.",
    ],
    'weakLocation': [
      "Waiting for a stronger GPS signal. Try an open area.",
      "GPS සංඥාව දුර්වලයි. එළිමහන් තැනකට ගිහින් බලන්න.",
    ],
    'openLocationSettings': ["Open phone settings", "ෆෝන් සැකසුම් අරින්න"],
    'distance': ['Distance', 'දුර'],
    'time': ['Trip time', 'ගමන් කාලය'],
    'startChecks': ["Turn on safety checks", "ආරක්ෂක පරීක්ෂා පටන් ගන්න"],
    'stopChecks': ["Turn off safety checks", "ආරක්ෂක පරීක්ෂා නවත්වන්න"],
    'startTrip': ['Start a trip', 'ගමනක් අරඹන්න'],
    'endTrip': ['Finish this trip', 'මේ ගමන අවසන් කරන්න'],
    'moreDetails': ["More about this drive", "ගමන ගැන තව බලන්න"],
    'phoneBattery': ["Phone battery", "ෆෝන් එකේ බැටරිය"],
    'charging': ['Charging', 'චාජ් වෙමින්'],
    'notCharging': ["On battery", "චාජරයට සම්බන්ධ නැහැ"],
    'locationReady': ["Location found", "GPS දත්ත ලැබෙනවා"],
    'locationNeeded': [
      "Turn on location for speed and trips",
      "වේගය හා ගමන් බලන්න GPS ක්‍රියාත්මක කරන්න",
    ],
    'soundReady': ["Sound checks are on", "ගැටීම් හඬ පරීක්ෂාව වැඩ කරනවා"],
    'soundUnavailable': [
      "Sound checks are unavailable",
      "ගැටීම් හඬ පරීක්ෂාව වැඩ කරන්නේ නැහැ",
    ],
    'movementReady': ["Movement checks are on", "චලන පරීක්ෂා වැඩ කරනවා"],
    'movementUnavailable': [
      "Movement checks are unavailable",
      "චලන දත්ත ලැබෙන්නේ නැහැ",
    ],
    'cameraCheck': ["Check your camera", "කැමරාව බලන්න"],
    'cameraCheckBody': [
      "Check that your eyes can be seen before driving.",
      "ගමනට කලින් ඇස් කැමරාවට පැහැදිලිව පේනවද බලන්න.",
    ],
    'emergency': ['Emergency help', 'හදිසි උදව්'],
    'help': ['Help & support', 'උදව් හා සහාය'],
    'cameraStarting': ["Opening your camera…", "කැමරාව පටන් ගන්නවා…"],
    'cameraAnalysisWait': [
      'Camera is on. Eye checks are reconnecting…',
      'කැමරාව ක්‍රියාත්මකයි. ඇස් පරීක්ෂාව නැවත සම්බන්ධ කරමින්…',
    ],
    'cameraReady': ["Your eyes can be checked", "ඇස් පැහැදිලිව පේනවා"],
    'faceMissing': ["We can’t see your face", "මුහුණ පේන්නේ නැහැ"],
    'eyesHidden': [
      "Your eyes aren’t clear enough",
      "ඇස් පැහැදිලිව පේන්නේ නැහැ",
    ],
    'cameraFailed': ["The camera couldn’t start", "කැමරාව පටන් ගන්න බැරි වුණා"],
    'cameraRetryBody': [
      "We’re reconnecting the camera. Tap Retry if it does not recover.",
      "කැමරාව නැවත සම්බන්ධ කරනවා. වැඩ කළේ නැත්නම් නැවත උත්සාහ කරන්න.",
    ],
    'cameraPermission': [
      "Allow camera access to check your eyes",
      "ඇස් බලන්න කැමරා අවසරය දෙන්න",
    ],
    'cameraHot': [
      "Camera paused while your phone cools",
      "ෆෝන් එක සිසිල් වෙනකල් කැමරාව නවත්තලා",
    ],
    'cameraOff': ['Camera checks are off', 'කැමරා පරීක්ෂා නවතා ඇත'],
    'cameraIdle': [
      "Camera starts when your trip begins",
      "ගමන පටන් ගත්තම කැමරාව වැඩ කරනවා",
    ],
    'cameraRest': [
      "Next camera check in {seconds}s",
      "ඊළඟ කැමරා පරීක්ෂාව තත්පර {seconds}කින්",
    ],
    'cameraCurrent': ["Checking for signs of tiredness", "නිදිමත ලකුණු බලනවා"],
    'cameraSlow': ['The camera is catching up', 'කැමරාව සූදානම් වෙමින් පවතී'],
    'cameraAdvice': [
      "Face the camera in a bright place. Adjust glasses to reduce reflections.",
      "ආලෝකය තියෙන තැනක කැමරාවට මුහුණ දෙන්න. කණ්ණාඩියේ දිලිසීම අඩු කරගන්න.",
    ],
    'cameraPrivacy': [
      'This check stays live while this screen is open. Short checks during driving save battery. Nothing is recorded.',
      'මේ තිරය විවෘත විට කැමරාව දිගටම ක්‍රියාත්මකයි. ගමනේදී කෙටි පරීක්ෂාවලින් බැටරිය ඉතිරි කරයි. කිසිවක් පටිගත නොකරයි.',
    ],
    'cameraPositionReady': [
      'Check that your face is clearly in view before you drive.',
      'ගමන පටන් ගන්න කලින් කැමරාවට මුහුණ පැහැදිලිව පේනවද බලන්න.',
    ],
    'retry': ['Try again', 'නැවත උත්සාහ කරන්න'],
    'finishSetup': ['Finish setup', 'සැකසීම අවසන් කරන්න'],
    'continueForNow': ['Continue for now', 'දැනට ඉදිරියට යන්න'],
    'back': ['Back', 'ආපසු'],
    'close': ['Close', 'වසන්න'],
    'done': ['Done', 'හරි'],
    'cancel': ['Cancel', 'අවලංගු කරන්න'],
    'save': ['Save', 'සුරකින්න'],
    'saved': ["Saved on this phone", "ෆෝන් එකේ සුරැකුණා"],
    'somethingStopped': [
      "Some checks need attention",
      "සමහර පරීක්ෂා වැඩ කරන්නේ නැහැ",
    ],
    'recovering': [
      "We’re trying to restore them. Open Help if this continues.",
      "ඒවා නැවත පටන් ගන්න උත්සාහ කරනවා. දිගටම මෙහෙම නම් උදව් කොටස බලන්න.",
    ],
    'operationFailed': [
      'That didn’t work. Please try again.',
      'එය කළ නොහැකි විය. නැවත උත්සාහ කරන්න.',
    ],
    'androidOnly': [
      'Safety checks need the Android app.',
      'ආරක්ෂක පරීක්ෂා සඳහා Android යෙදුම අවශ්‍යයි.',
    ],
    'profile': ['Your details', 'ඔබේ තොරතුරු'],
    'profileHint': [
      "Used in emergency messages. Stored only on this phone.",
      "හදිසි පණිවිඩවලට මේ තොරතුරු ගන්නවා. ෆෝන් එකේ විතරයි තියෙන්නේ.",
    ],
    'name': ['Your name', 'ඔබේ නම'],
    'phone': ['Your phone number', 'ඔබේ දුරකථන අංකය'],
    'plate': ['Vehicle number', 'වාහන අංකය'],
    'contact': ['Emergency contact number', 'හදිසියකදී අමතන අංකය'],
    'vehicle': ['Vehicle', 'වාහනය'],
    'driverPosition': [
      'Your position in the camera image',
      'කැමරා රූපයේ ඔබ සිටින පැත්ත',
    ],
    'left': ['Left', 'වම'],
    'center': ['Centre', 'මැද'],
    'right': ['Right', 'දකුණ'],
    'language': ['App language', 'යෙදුමේ භාෂාව'],
    'smsLanguage': ['Message language', 'පණිවිඩ භාෂාව'],
    'voiceEnglish': [
      "Spoken warnings stay in English.",
      "හඬින් දෙන දැනුම්දීම් ඉංග්‍රීසියෙන් ඇහෙයි.",
    ],
    'autoArm': [
      "Resume checks when I open DriveSense",
      "DriveSense ඇරියම පරීක්ෂා නැවත පටන් ගන්න",
    ],
    'autoArmHint': [
      'Android may ask you to reopen the app after stopping it.',
      'යෙදුම නැවැත්වූ පසු නැවත විවෘත කිරීමට Android ඉල්ලා සිටිය හැකියි.',
    ],
    'cameraSwitch': [
      "Check tiredness with the camera",
      "කැමරාවෙන් නිදිමත ලකුණු බලන්න",
    ],
    'permissions': ['Phone permissions', 'දුරකථන අවසර'],
    'permissionsHint': [
      'Allow location, camera, microphone and notifications.',
      'ස්ථානය, කැමරාව, මයික්‍රෆෝනය සහ දැනුම්දීම් සඳහා අවසර දෙන්න.',
    ],
    'phoneSettings': ['Open phone settings', 'දුරකථන සැකසුම් විවෘත කරන්න'],
    'alarmHint': [
      "Check your phone’s alarm volume too.",
      "ෆෝන් එකේ ඇලාරම් හඬත් ඇහෙන තරමට තියෙනවද බලන්න.",
    ],
    'speechVolume': ['Spoken warning volume', 'හඬ දැනුම්දීම් මට්ටම'],
    'emergencySettings': ['Calls & messages', 'ඇමතුම් හා පණිවිඩ'],
    'automaticDispatch': [
      "Automatic emergency SMS & call",
      "ස්වයංක්‍රීය හදිසි SMS හා ඇමතුම්",
    ],
    'automaticDispatchHint': [
      "DriveSense texts your saved emergency contact. After the message is queued, you have 20 seconds to respond before it calls the same contact.",
      "DriveSense සුරැකි හදිසි අංකයට SMS එකක් යවනවා. පණිවිඩය යවන්න සූදානම් කළ පසු තත්පර 20ක් ඇතුළත ප්‍රතිචාරයක් නැත්නම් ඒ අංකයටම අමතනවා.",
    ],
    'countdownSetting': [
      'Time to respond: {seconds}s',
      'ප්‍රතිචාරයට කාලය: තත්පර {seconds}',
    ],
    'phoneNumberError': [
      'Enter a complete phone number.',
      'සම්පූර්ණ දුරකථන අංකයක් යොදන්න.',
    ],
    'economy': ['Estimated km per litre', 'ලීටරයට කි.මී. ඇස්තමේන්තුව'],
    'economyError': [
      'Enter a number between 1 and 150.',
      '1 සිට 150 දක්වා අංකයක් යොදන්න.',
    ],
    'areYouSafe': ['Are you safe?', 'ඔබ ආරක්ෂිතද?'],
    'respondSeconds': [
      'Please respond within {seconds}s',
      'තත්පර {seconds}ක් ඇතුළත ප්‍රතිචාර දක්වන්න',
    ],
    'imSafe': ['I am safe — cancel alert', 'මම ආරක්ෂිතයි — ඇඟවීම අවලංගු කරන්න'],
    'alertOffHint': [
      'Messages and calls are off. This will not contact anyone.',
      'පණිවිඩ හා ඇමතුම් නවතා ඇත. මෙයින් කිසිවකු අමතන්නේ නැහැ.',
    ],
    'alertOnHint': [
      "Your saved emergency contact will be alerted if you don’t cancel.",
      "අවලංගු නොකළොත් සුරැකි හදිසි අංකයට දැනුම් දෙනවා.",
    ],
    'startAlert': ['Start emergency alert', 'හදිසි ඇඟවීම අරඹන්න'],
    'confirmAlert': ['Start an alert?', 'ඇඟවීමක් අරඹන්නද?'],
    'confirmAlertBody': [
      'This starts a countdown. Cancel if you are safe.',
      'මෙය ගණන් කිරීමක් අරඹයි. ආරක්ෂිත නම් අවලංගු කරන්න.',
    ],
    'callPermissions': [
      'Allow calls & messages',
      'ඇමතුම් හා පණිවිඩ අවසර දෙන්න',
    ],
    'tripHistory': ['Your journeys', 'ඔබේ ගමන්'],
    'tripHistoryHint': [
      "Saved only on this phone.",
      "මේ ෆෝන් එකේ විතරයි තියෙන්නේ.",
    ],
    'noTrips': ['Your first journey starts here', 'ඔබේ පළමු ගමන මෙතැනින්'],
    'noTripsBody': [
      "Turn on checks and take a trip. Your route and summary will appear here.",
      "පරීක්ෂා පටන් අරන් ගමනක් යන්න. ගමන් විස්තර මෙතන පෙනෙයි.",
    ],
    'completed': ['Completed', 'අවසන්'],
    'interrupted': [
      'In progress or interrupted',
      'ක්‍රියාත්මක හෝ අතරමග නැවතුණු',
    ],
    'tripSummary': ["Trip summary", "ගමන් විස්තර"],
    'drivingScore': ['Driving score', 'රිය පැදවීමේ ලකුණු'],
    'scoreHint': [
      'An estimate from recorded events. Missing checks can hide risks.',
      'සටහන් වූ සිදුවීම් මත ඇස්තමේන්තුවකි. පරීක්ෂා නොවූ විට අවදානම් මඟහැරිය හැකියි.',
    ],
    'drivingEvents': ['Driving changes', 'රිය පැදවීමේ වෙනස්කම්'],
    'tiredEvents': ['Tiredness warnings', 'නිදිමත ඇඟවීම්'],
    'eyeCoverage': [
      'Eyes observed for {seconds}s of this trip',
      'මේ ගමනේ තත්පර {seconds}ක් ඇස් නිරීක්ෂණය විය',
    ],
    'fuelEstimate': ['Estimated fuel', 'ඉන්ධන ඇස්තමේන්තුව'],
    'fuelHint': [
      'Based on your saved estimate, not measured fuel.',
      'සුරැකි ඇස්තමේන්තුව මතයි. සැබෑ ඉන්ධන මිනුමක් නොවේ.',
    ],
    'carbonEstimate': ['Estimated petrol CO₂', 'පෙට්‍රල් CO₂ ඇස්තමේන්තුව'],
    'mapTitle': ['Around your route', 'ඔබේ මාර්ගය අවට'],
    'mapHint': [
      'Map pictures need internet. Trips are still saved without it.',
      'සිතියම් රූප සඳහා අන්තර්ජාලය අවශ්‍යයි. එය නැතිවත් ගමන් සුරකියි.',
    ],
    'zones': ['Danger-zone alerts', 'අනතුරු බහුල ස්ථාන'],
    'noZones': [
      'No danger zones loaded yet',
      'තවම අනතුරු බහුල ස්ථාන එක් කර නැහැ',
    ],
    'noZonesHint': [
      'Add verified location data for nearby warnings.',
      'අසල ඇඟවීම් සඳහා තහවුරු කළ ස්ථාන දත්ත එක් කරන්න.',
    ],
    'zoneCount': ['{count} locations available', 'ස්ථාන {count}ක් ඇත'],
    'allZones': ['All provinces', 'ඔක්කොම පළාත්'],
    'westernProvince': ['Western', 'බස්නාහිර'],
    'wayambaProvince': ['Wayamba', 'වයඹ'],
    'southernProvince': ['Southern', 'දකුණ'],
    'showZone': ['Show this 100 m zone', 'මේ මීටර් 100 සීමාව බලන්න'],
    'zoneRepresentative': [
      'A warning point on the named road or in the named area. The original list does not identify an exact crash position.',
      'නම සඳහන් පාරේ හෝ ප්‍රදේශයේ ඇඟවීම් දෙන තැනක්. මුල් ලැයිස්තුවේ අනතුර වුණු තැන හරියටම සඳහන් නැහැ.',
    ],
    'activeZones': [
      '{count} alert zones · {review} locations need checking',
      'ඇඟවීම් දෙන ස්ථාන {count}යි · තව බලන්න ඕන ස්ථාන {review}යි',
    ],
    'zoneReady': ['100 m warning zone', 'මීටර් 100 ඇතුළත ඇඟවීමක්'],
    'zoneReview': [
      'Position needs checking · alerts off',
      'තැන හරියට බලන්න ඕනේ · ඇඟවීම් නැහැ',
    ],
    'zoneEvidence': ['What we know', 'අපි දන්න තොරතුරු'],
    'zoneSevere': [
      'A past study found more severe crashes here. This is historical evidence, not a live risk ranking.',
      'කලින් කළ අධ්‍යයනයක මෙතැන බරපතළ අනතුරු වැඩි බව සඳහන්. මේක පැරණි දත්ත මත පදනම් වූ තොරතුරක්.',
    ],
    'zoneStudy': [
      'A published study identifies this area as crash-prone. It does not establish today’s exact risk.',
      'ප්‍රකාශිත අධ්‍යයනයක මේ ප්‍රදේශයේ අනතුරු බහුල බව සඳහන්. දැන් තියෙන අවදානම හරියටම කියන්න බැහැ.',
    ],
    'zoneReported': [
      'Included in the team’s supplied list. Crash frequency and severity have not been independently confirmed.',
      'කණ්ඩායම දුන් ලැයිස්තුවේ තියෙන තැනක්. අනතුරු ගණන හෝ බරපතළ බව වෙනම තහවුරු කරලා නැහැ.',
    ],
    'zonePosition': ['Map position', 'සිතියමේ තැන'],
    'zonePositionReady': [
      'Matched to a named map feature or junction. Positions are approximate; a warning is not guaranteed.',
      'සිතියමේ නම සඳහන් තැනකට ගැළපුවා. තැන ආසන්න වශයෙන් දක්වන්නේ; හැම විටම ඇඟවීමක් ලැබෙන බවට සහතික වෙන්න බැහැ.',
    ],
    'zonePositionReview': [
      'The supplied point cannot yet be matched closely enough for a 100 m warning. It is kept for review and is not shown as an active zone.',
      'දුන් තැන මීටර් 100 ඇඟවීමකට ගැළපෙන තරම් හරියට තහවුරු නැහැ. නැවත බලන්න තියාගෙන තියෙනවා; ඇඟවීම් දෙන්නේ නැහැ.',
    ],
    'zoneHint': [
      'One notice on entering a 100 m zone. Speech needs reliable GPS and movement. Nearby warnings share a five-minute quiet period; the same place will not repeat during a visit.',
      'මීටර් 100 ඇතුළට එද්දී එක වරක් දන්වනවා. හඬ ඇඟවීමට හොඳ GPS සංඥාවක් හා ගමන් කරන බව අවශ්‍යයි. ළඟ ළඟ තැන්වල හඬ ඇඟවීම් අතර විනාඩි පහක් තියෙනවා. එකම තැන ඉද්දී නැවත නැවත දන්වන්නේ නැහැ.',
    ],
    'source': ['Source', 'මූලාශ්‍රය'],
    'period': ['Recorded period', 'සටහන් කාලය'],
    'unknownPeriod': ['Period not provided', 'කාලය සඳහන් නැහැ'],
    'sourceInfo': ['Location details', 'ස්ථාන තොරතුරු'],
    'helpTitle': ["How can we help?", "මොනවද දැනගන්න ඕනේ?"],
    'helpCamera': [
      'The camera won’t show my face',
      'කැමරාවට මගේ මුහුණ පෙනෙන්නේ නැහැ',
    ],
    'helpCameraBody': [
      "Use good light and reduce reflections on glasses. Tap Retry if no picture appears. Covered phones pause eye checks; missing faces lead to occasional checks. Driving patterns cannot confirm sleep.",
      "හොඳ ආලෝකයක් තියෙන තැනක මුහුණ කැමරාවට පේන්න තියාගන්න. කණ්ණාඩියේ දිලිසීම අඩු කරගන්න. රූපය පේන්නේ නැත්නම් නැවත උත්සාහ කරන්න. සාක්කුවේ හෝ මුහුණ නොපෙනෙන විට ඇස් පරීක්ෂාවට විරාමයක් දෙනවා.",
    ],
    'helpAutomatic': [
      'Why must I reopen the app?',
      'යෙදුම නැවත විවෘත කළ යුත්තේ ඇයි?',
    ],
    'helpAutomaticBody': [
      'Android can stop background camera and microphone access. Reopen DriveSense to resume checks. Trips start automatically while checks stay on.',
      'Android පසුබිම් කැමරා හා මයික්‍රෆෝන ප්‍රවේශය නැවැත්විය හැකියි. නැවත පරීක්ෂා ඇරඹීමට DriveSense විවෘත කරන්න. පරීක්ෂා ක්‍රියාත්මක නම් ගමන් ස්වයංක්‍රීයව අරඹයි.',
    ],
    'helpEmergency': [
      'How do emergency alerts work?',
      'හදිසි ඇඟවීම් ක්‍රියා කරන්නේ කෙසේද?',
    ],
    'helpEmergencyBody': [
      "You have 30 seconds to cancel a possible crash alert. When several readings point to a severe crash, the message can be queued immediately. SMS goes to your saved relative. If you don’t respond within another 20 seconds, DriveSense calls that relative.",
      "අනතුරක් වෙලා ඇති කියලා දැනුම් දුන්නොත් අවලංගු කරන්න තත්පර 30ක් තියෙනවා. දත්ත කිහිපයකින් බරපතළ අනතුරක් පෙන්නුවොත් වහාම SMS යවන්න සූදානම් කරනවා. SMS එක සුරැකි නෑයාට යවනවා. තව තත්පර 20ක් ඇතුළත ප්‍රතිචාරයක් නැත්නම් ඒ නෑයාටම අමතනවා.",
    ],
    'privacy': ['Your privacy', 'ඔබේ පෞද්ගලිකත්වය'],
    'privacyBody': [
      'No photos, video or audio recordings. Trips and warnings stay here. Maps request pictures online. Shared reports may contain locations and phone details.',
      'ඡායාරූප, වීඩියෝ හෝ හඬ පටිගත කිරීම් නැහැ. ගමන් හා ඇඟවීම් මෙහි පවතී. සිතියම් රූප අන්තර්ජාලයෙන් ගනී. බෙදාගන්නා වාර්තාවල ස්ථාන හා දුරකථන තොරතුරු තිබිය හැකියි.',
    ],
    'shareReport': ['Share a report', 'වාර්තාවක් බෙදාගන්න'],
    'shareHint': [
      'Includes phone information, recent trip locations and error details. Choose who receives it.',
      'දුරකථන තොරතුරු, මෑත ගමන් ස්ථාන හා දෝෂ විස්තර ඇතුළත් වේ. ලැබෙන්නේ කාටදැයි ඔබ තෝරන්න.',
    ],
    'share': ['Share', 'බෙදාගන්න'],
    'deleteHistory': ['Delete saved trips', 'සුරැකි ගමන් මකන්න'],
    'deleteHint': [
      'Turn off checks first. This cannot be undone.',
      'පළමුව පරීක්ෂා නවත්වන්න. මෙය නැවත ලබාගත නොහැකියි.',
    ],
    'deleteConfirm': ['Delete trips and warnings?', 'ගමන් හා ඇඟවීම් මකන්නද?'],
    'delete': ['Delete', 'මකන්න'],
    'version': ["DriveSense 1.0.2", "DriveSense 1.0.2"],
    'warningEye': [
      "Your eyes stayed closed. Stop safely and rest.",
      "ඇස් වැහිලා තිබුණා. පරිස්සමට නවත්තලා විවේකයක් ගන්න.",
    ],
    'warningNod': [
      "Your head keeps dropping. Take a break.",
      "හිස නැවත නැවත පහළට වැටෙනවා. විවේකයක් ගන්න.",
    ],
    'warningFatigue': [
      "You may be getting tired. Stop safely for a break.",
      "නිදිමත එනවා වගේ. පරිස්සමට නවත්තලා විවේකයක් ගන්න.",
    ],
    'warningEyesHidden': [
      "We can’t see your eyes clearly. Adjust the phone when safe.",
      "ඇස් පැහැදිලිව පේන්නේ නැහැ. පරිස්සම් වෙලාවක ෆෝන් එක සකසන්න.",
    ],
    'warningMotion': [
      "A sudden driving change was noticed. Stay alert.",
      "ගමනේ හදිසි වෙනසක් දැක්කා. අවධානයෙන් යන්න.",
    ],
    'warningZone': [
      "A danger zone is within 100 m. Take care.",
      "මීටර් 100ක් ඇතුළත අනතුරු බහුල තැනක් තියෙනවා. පරිස්සමෙන් යන්න.",
    ],
    'warningZoneEarly': [
      "A danger zone is ahead. Take care.",
      "ඉස්සරහ අනතුරු බහුල තැනක් තියෙනවා. පරිස්සමෙන් යන්න.",
    ],
    'eventTrip': ['Trip update', 'ගමන් තොරතුරක්'],
    'eventBraking': ['Sudden braking', 'හදිසි තිරිංග'],
    'eventMotion': ['Driving change', 'රිය පැදවීමේ වෙනසක්'],
    'eventFatigue': ['Tiredness warning', 'නිදිමත ඇඟවීමක්'],
    'eventYawn': ['Possible yawn', 'ඈනුමක ලකුණක්'],
    'eventLooking': ['Looked away', 'වෙනත් පැත්තක් බැලීම'],
    'eventZone': ['Danger zone nearby', 'අසල අනතුරු බහුල ස්ථානයක්'],
    'eventAlert': ['Emergency alert update', 'හදිසි ඇඟවීම් තොරතුරක්'],
    'eventOther': ['Safety check update', 'ආරක්ෂක පරීක්ෂා තොරතුරක්'],
    'recentEvents': ['Recent notices', 'මෑත දැනුම්දීම්'],
    'earlyEstimate': [
      'An estimate, not a guarantee of safety.',
      'ඇස්තමේන්තුවකි. ආරක්ෂාව සහතික කිරීමක් නොවේ.',
    ],
    'automatic': ['Automatic trips', 'ස්වයංක්‍රීය ගමන්'],
    'alertWaiting': ['Waiting for your response', 'ඔබේ ප්‍රතිචාරය බලා සිටියි'],
    'alertCancelled': [
      'Alert cancelled. Checks continue.',
      'ඇඟවීම අවලංගු කළා. පරීක්ෂා දිගටම ක්‍රියාත්මකයි.',
    ],
    'alertDisabled': [
      'No messages sent — sending is off.',
      'පණිවිඩ යැවීම නවතා ඇති නිසා යැව්වේ නැහැ.',
    ],
    'alertAttempted': [
      'Contact attempts are recorded in Help.',
      'ඇමතීමට කළ උත්සාහ උදව් තුළ සටහන් වී ඇත.',
    ],
  };
  String warning(String value) => call(switch (value) {
    'Eyes closed. Stop safely and rest' => 'warningEye',
    'Repeated head nodding. Take a break' => 'warningNod',
    'Repeated head movement. Stay alert and rest if tired' => 'warningHead',
    'Possible fatigue. Stop safely for a break' => 'warningFatigue',
    'We cannot see your eyes clearly. Check your phone position when safe' =>
      'warningEyesHidden',
    'Driving irregularity. Stay alert' => 'warningMotion',
    'Repeated driving changes. Stop safely for a break' =>
      'warningDrivingBreak',
    'You have been driving for a while. Stop safely for a break' =>
      'warningTimeBreak',
    'Crash hotspot within one hundred metres. Take care' => 'warningZone',
    'Approaching a known crash hotspot' => 'warningZoneEarly',
    _ => 'areYouSafe',
  });
  String event(String type) => call(switch (type) {
    'trip' => 'eventTrip',
    'braking' => 'eventBraking',
    'motion' => 'eventMotion',
    'fatigue' || 'confirmed_fatigue' => 'eventFatigue',
    'head_movement' => 'eventHead',
    'bump' => 'eventBump',
    'phone_movement' => 'eventPhoneMovement',
    'risk_pattern' => 'eventPattern',
    'break_reminder' => 'eventBreak',
    'yawn' => 'eventYawn',
    'looking_away' => 'eventLooking',
    'hotspot' => 'eventZone',
    'sos_countdown' || 'sos_cancelled' || 'dispatch' => 'eventAlert',
    _ => 'eventOther',
  });
}
