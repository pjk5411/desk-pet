package com.pjk5411.deskpet;

/** 펫 4마리 기본 정보. {id, 이름, 종류, 이모지} */
public final class PetData {

    private PetData() { }

    public static final String[][] PETS = {
            {"dino", "띠노", "아기 민트 공룡", "🦕"},
            {"cat", "별이", "우주 치즈 냥이", "🐱"},
            {"redpanda", "포포", "아기 레서판다", "🦝"},
            {"bunny", "몽이 & 삐약", "토끼와 병아리", "🐰"}
    };

    public static final String[] DEFAULT_PHRASES = {
            "로희야 사랑해!",
            "물 한 모금 마실래?",
            "아빠 최고!",
            "스트레칭 하자~"
    };

    public static String[] byId(String id) {
        for (String[] p : PETS) {
            if (p[0].equals(id)) return p;
        }
        return PETS[0];
    }
}
