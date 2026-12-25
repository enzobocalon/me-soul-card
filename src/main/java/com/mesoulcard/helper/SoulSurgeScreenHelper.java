package com.mesoulcard.helper;

import com.mesoulcard.common.interfaces.IAccelerationReceiver;
import com.mesoulcard.common.interfaces.ISoulSurgeScreenAccessor;
import com.mesoulcard.core.Registration;
import com.mesoulcard.widgets.SoulSurgeButton;

public class SoulSurgeScreenHelper {
  private boolean lastUpgradeState = false;
  private SoulSurgeButton soulSurgeButton;
  private final ISoulSurgeScreenAccessor screen;

  public SoulSurgeScreenHelper(ISoulSurgeScreenAccessor screen) {
    this.screen = screen;
  }

  public void init() {
    soulSurgeButton = new SoulSurgeButton(btn -> {});
    screen.mesoulcard$addToLeftToolbar(soulSurgeButton);
    updateButtonVisibility();
  }

  public void update() {
    boolean currentState = screen.mesoulcard$hasUpgradeInstalled(Registration.SOUL_CARD.get());

    if (currentState != lastUpgradeState) {
      lastUpgradeState = currentState;
      updateButtonVisibility();
      screen.mesoulcard$repositionElements();
    }

    var menu = screen.mesoulcard$getMenu();
    if (menu instanceof IAccelerationReceiver receiver) {
      soulSurgeButton.setState(receiver.meSoulCard$getClientMultiplier(), receiver.meSoulCard$getClientStatus());
    }
  }

  private void updateButtonVisibility() {
    soulSurgeButton.setVisibility(screen.mesoulcard$hasUpgradeInstalled(Registration.SOUL_CARD.get()));
  }
}
