package com.levilauncher.ingamebrowser;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

final class BrowserLogo {
    private static final String PNG_BASE64 =
        "iVBORw0KGgoAAAANSUhEUgAAAIAAAACABAMAAAAxEHz4AAAAGFBMVEX////+/v78/Pzm5uZYWFgFBQUBAQEAAADRjDtUAAAH" +
        "qklEQVR42u1ZXW8jSRW9VRkgo9F0fWRmYRbcn0HLCskzbluwDys0OPMf+B088ZeQeOAZsY6WEY+2s4l4YKW4vxwxWbGuru5Z" +
        "Kd5h0sWDY7u63W0nDEhIO36JFHcfn3vr3nNPVaHfwbt9MLwHeA/wXwC4t/XbVElAlP2HAGmKbeAAUESM3R0glQ6DQElA1HVB" +
        "IHZHAMHZRKZKRICdgCEfQucuACpyRDD7AgAxUBOAvdR1BKa3BlCxM5qdgKukSgExRINh2OkWsg5h79O6983RKHLhlZzPAWB+" +
        "lbIP/xHO9z7I9m/FQMXmeIBZUFoQRoYAZg2HGoDYHA/cIK2uqTsEMG/DQJjjgRNsPhnwIYBydpZywccDJ6xf2eHEiXYySK4b" +
        "3gcQfMie7VoF8cHw21dN1XnF/v7gim0NQeHxWbqlPVoTW24FyGbHxrbei89PyDaAwjh35DYAxY/jaEsSk7dnxXb9EHbw62YG" +
        "hTkxdylQMo5lI0AenEW7AIpWoJoAVLGbANhT2hhCKnYTYEnfV7IBIJ/tJMDTrh9wUr8KResPxa73Ra8f8MlratcxSMbWriEi" +
        "ep7AD8/1VK0ZKOPLjSLmFADUsreQ8cgzk9ZnZyhmtAaAVIuIk1Dc/AUAQNb0l2Zijk4JzVANQPKVGVUCFl1EQcmRcEIAsKYv" +
        "2rE1Praj/OK3myEo48tqwjznwAaAgomxE4I97T8N3eHACQHUOoZ7TRFg0fMWucbdgg3sPH7hB+75wAkBCnsdw711IxM9h8g4" +
        "9CwoQgmI27kPx6rnB+5kxEIAgExYsAPA+saz1SidRYA7Mw/7198cBXh2nixYZifPq5KmVHg51wLIP/1IjQevMpcVYYAwcvaK" +
        "N62/nhk3zzCO9ssMFDnVU2A+bqvxAFtpAIgbQ/Ckiemfz4ybLlAPV0lYAuRf6xHwi99EXw+cMAQAJQQfQj82glOy6qJ1Epal" +
        "LGd6lxpHka7ugg9PTDKw1l2YraRxCUD2NAOAL9rmOdOmg2DHyfS5vsokqyRx/8f745ViWz9Fs79c6c/PrTdPn/xpLUXq/oP9" +
        "/RJAevnx/S/oIsfo9Sfkbz8oq3N++WH2vfl6nX74CGgpBG4l/tN88T/m2BvaVLRCzLWhJAUt5UBOEiN50V4gGF6yqU3JienH" +
        "2gSSpJSDy39+9XOx9+Q6UQBo72fm7zekQZnX8++vY8DZJ0hnQPPhwBUHhyYDQJkdkk05ygQm2lIrpIegjMIdjd3A66YOGJ1k" +
        "VgdwYh6sY1BwM1/w0hcF1vHYCQ6PQptyI6sZkIrEDtIEUJYYQAZR6/jUDv2jCBNyWgfwMMs01SUgq6octz47sxK/H9thraVE" +
        "AhO7we4jBQAqfjhJzMTvIFE7H6KQ6sA3lm/RjdlbAACVSwrGtBMpWmcSkASQek5KhaQWDm044QWnDR5DwUG2JqBKeqBWfYv6" +
        "oQW1CApFegpkrc0TbESfQSODRbJqkijFsnJS8/hUxfUMDIm0ugpVvVONWwhQPQN6q12bQu+67VP/DxvPBhKyec9E/5VpzyFL" +
        "1lZiTjVk8hg1MJAN6QZAddzw6ru1fuJ6BAR2tLmoS0lDmvI0M9CUipYkTRc7tOi7mtTSUnAo0xVJD0EpXrs2tlPKLZUNSSxI" +
        "VL9nULzIoiZFAk2GjSx7WpMF9JoQfbKURxuyqDa1clIHkFmh0ouixCDX0pOfmJryrCunk8wsLdVWiYG+KVYkcuoAeKGPi6W0" +
        "LOuAS20A5NNfbeg3vmhb2rhQTqkOgCDtN/OJeZBUAcxOyc0TmpUAlDa1IA0j3q5QwFOnENrIXlFe9YKGrlpJ7lUomL5lnmkp" +
        "yCu9gHJtEwLJyHTbpT0ym7rJSDMdeLXuy0rM9IFe/OQsOUwdfavUN1sv9TLMNmxeaenzgb13tPZ9XPSe4aFVKoqsYraJkZU2" +
        "uMfPTRhgK5WAmBH1vOTty6JUFBmrnB/IQjNxkF8++NGT+4H81mUqlT2PPh7pvg/tfcwqZhvlRJ+phT2idhelswBwl3WVGpa2" +
        "IyizcHW/QN6elgYUmYDVLcJDQNwuZPA50VucHC4j0ABKSQCVDwFs7C3CI4OSHGop0M5Q5PW+LMnHZH71hgJAMXbgsnQug/PO" +
        "MgVrBiiv+ArBJ5PuhIKSpx2onOugVQo0f2C2XlZPfcgIAAAebTTWR4m9CYBkO6pwEJwCAFQ7E01/QWv2zijnG/5SCADAVeFl" +
        "fB2BrsolN77tY+itivWW39Sh2oF+oYuFTs/Y1KG6j9mJG/wB29ChWgJThzUAIOzdgoLp27TJoRjubgp46saNR2E48v64k8Bj" +
        "Ezd7JNNtOzvOcaZussVk4fwwpNveR6Jv2dtcGjno59sArMNOttXmocJvb7kNYFMvott9Ip+W9Lx6ENbfyNGGQzG9o6aDfC56" +
        "frLTqWLhNyBw0fNCe/fJNo98GLibR9tu0PNMfJuzdSv2YYBJeffMSNDzzPxWh/PIin0YpW6qQTiBrH+/9oICWXEP3VxQSEAU" +
        "AwQHnW5R9379DQeywq7gyysScQ+gd7crEkCO4HzyaHFJ4zHAR3e8pAHgqfQAAvcQEHUBBGqqrsZ7JsbSFLtLJ80bq3vLTRdj" +
        "73hVBgBsy0//T3dt7wG+cwD/Bh8rNy78qAbiAAAAAElFTkSuQmCC";

    private static Bitmap cached;

    private BrowserLogo() {}

    static synchronized Bitmap bitmap() {
        if (cached == null) {
            byte[] raw = Base64.decode(PNG_BASE64, Base64.DEFAULT);
            cached = BitmapFactory.decodeByteArray(raw, 0, raw.length);
        }
        return cached;
    }
}
