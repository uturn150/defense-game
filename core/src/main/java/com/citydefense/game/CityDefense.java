package com.citydefense.game;

import com.badlogic.gdx.Game;

public class CityDefense extends Game {
    @Override
    public void create() {
        setScreen(new IntroScreen(this));
    }
}
