/* The three colour sets of "Get up", for every moment of the app.
   light and dark: every ordinary screen. ring: while the alarm rings. up: "You're up". hunt: the neutral ground around
   a camera picture, the same in every set. A screen only ever uses the names; spec.md says what each is for. */
(function () {
  const hunt = {
    ground: '#c4c4c4', ink: '#121212', quiet: '#3a3a3a', accent: '#121212', soft: '#adadad', edge: '#4f4f4f', main: '#121212',
    mainInk: '#f4f4f4', chosen: '#121212', chosenInk: '#f4f4f4', off: '#666666', on: '#121212', error: '#121212', errorInk: '#f4f4f4',
    pad: '#1e1e1e', padInk: '#f4f4f4', hot: '#f4f4f4', hotInk: '#121212', idle: '#adadad', idleInk: '#3a3a3a', lit: '#f6f6f6', litInk: '#121212', line: '#9d9d9d',
  };
  window.LOOK = {
    daybreak: {
      name: 'Daybreak',
      dark: {
        ground: '#0a1824', ink: '#f3f8f6', quiet: '#9dbcc0', accent: '#ffb45c', soft: '#16303f', edge: '#6a8e99', line: '#1d3a49',
        main: '#ffb45c', mainInk: '#1a0f06', chosen: '#ffb45c', chosenInk: '#1a0f06', on: '#ffb45c', off: '#5f828d', error: '#ff8087', errorInk: '#2b0508',
        pad: '#16303f', padInk: '#f3f8f6', hot: '#ffb45c', hotInk: '#1a0f06',
        scene: { flat: '#33626d', shade: '#040c13', dig: '#3a7683', deep: '#08202e', rim: '#8cc6cf', key: 0.36 },
        awake: { flat: '#ffb45c', shade: '#040c13', dig: '#ffa94a', deep: '#8a3c0a', rim: '#ffd9a8', key: 0.62 },
      },
      light: {
        ground: '#cde6e3', ink: '#0b2530', quiet: '#31545d', accent: '#8f3a00', soft: '#b2d3d0', edge: '#4a7079', line: '#afd0cd',
        main: '#0f2a3a', mainInk: '#f3f8f6', chosen: '#0f2a3a', chosenInk: '#f3f8f6', on: '#b84c05', off: '#5d828a', error: '#a50f2d', errorInk: '#fff1f1',
        pad: '#0f2a3a', padInk: '#f3f8f6', hot: '#ffb45c', hotInk: '#1a0f06',
        scene: { flat: '#f5792b', shade: '#8fb6b7', dig: '#ff8a30', deep: '#b83a0c', rim: '#ffb67a', key: 0.7 },
        awake: { flat: '#12384a', shade: '#8fb6b7', dig: '#1b4d64', deep: '#04141f', rim: '#ffb67a', key: 0.7 },
      },
      ring: {
        ground: '#ff9440', ink: '#0a1c28', quiet: '#0a1c28', accent: '#0a1c28', soft: '#ffb273', edge: '#0a1c28', line: '#e37c2c',
        main: '#0f2a3a', mainInk: '#f3f8f6', chosen: '#0f2a3a', chosenInk: '#f3f8f6', on: '#0a1c28', off: '#8a4511', error: '#0a1c28', errorInk: '#fff3e2',
        pad: '#0f2a3a', padInk: '#f3f8f6', hot: '#ffb45c', hotInk: '#1a0f06', lit: '#fff6e9', litInk: '#0a1c28', idle: '#0f2a3a', idleInk: '#9dbcc0',
        scene: { flat: '#12384a', shade: '#c95f1b', dig: '#17475e', deep: '#03101a', rim: '#ffb67a', key: 0.9 },
      },
      up: {
        ground: '#cde6e3', ink: '#0b2530', quiet: '#31545d', accent: '#8f3a00', soft: '#b2d3d0', edge: '#4a7079', line: '#afd0cd',
        main: '#0f2a3a', mainInk: '#f3f8f6', chosen: '#0f2a3a', chosenInk: '#f3f8f6', on: '#b84c05', off: '#5d828a', error: '#a50f2d', errorInk: '#fff1f1',
        scene: { flat: '#f5792b', shade: '#8fb6b7', dig: '#ff8a30', deep: '#b83a0c', rim: '#ffb67a', key: 0.8 },
      },
    },
    graphite: {
      name: 'Graphite',
      dark: {
        ground: '#131517', ink: '#f2f2ee', quiet: '#a7adb2', accent: '#ffd21a', soft: '#272b2f', edge: '#7f878e', line: '#2b2f33',
        main: '#ffd21a', mainInk: '#131517', chosen: '#ffd21a', chosenInk: '#131517', on: '#ffd21a', off: '#727a81', error: '#ff7f7a', errorInk: '#2b0606',
        pad: '#272b2f', padInk: '#f2f2ee', hot: '#ffd21a', hotInk: '#131517',
        scene: { flat: '#555b62', shade: '#070809', dig: '#666d75', deep: '#14171a', rim: '#c3cad1', key: 0.42 },
        awake: { flat: '#ffd21a', shade: '#070809', dig: '#ffc814', deep: '#8a5200', rim: '#ffe79a', key: 0.7 },
      },
      light: {
        ground: '#e4e6e4', ink: '#131517', quiet: '#4b5157', accent: '#131517', soft: '#c9cccb', edge: '#6b7177', line: '#c6c9c8',
        main: '#131517', mainInk: '#f2f2ee', chosen: '#131517', chosenInk: '#f2f2ee', on: '#131517', off: '#757b81', error: '#ad1220', errorInk: '#fff1f1',
        pad: '#1b1e21', padInk: '#f2f2ee', hot: '#ffd21a', hotInk: '#131517',
        scene: { flat: '#f7bd00', shade: '#a6aaa8', dig: '#ffc814', deep: '#a85f00', rim: '#ffdf70', key: 0.75 },
        awake: { flat: '#1f2326', shade: '#a6aaa8', dig: '#33383d', deep: '#060708', rim: '#ffe27a', key: 0.8 },
      },
      ring: {
        ground: '#ffd21a', ink: '#131517', quiet: '#131517', accent: '#131517', soft: '#ffe26b', edge: '#131517', line: '#dfb400',
        main: '#1b1e21', mainInk: '#f2f2ee', chosen: '#1b1e21', chosenInk: '#f2f2ee', on: '#131517', off: '#7d6500', error: '#131517', errorInk: '#ffffff',
        pad: '#1b1e21', padInk: '#f2f2ee', hot: '#ffd21a', hotInk: '#131517', lit: '#ffffff', litInk: '#131517', idle: '#1b1e21', idleInk: '#a7adb2',
        scene: { flat: '#1f2326', shade: '#cfa200', dig: '#33383d', deep: '#060708', rim: '#ffe27a', key: 1 },
      },
      up: {
        ground: '#e4e6e4', ink: '#131517', quiet: '#4b5157', accent: '#131517', soft: '#c9cccb', edge: '#6b7177', line: '#c6c9c8',
        main: '#131517', mainInk: '#f2f2ee', chosen: '#131517', chosenInk: '#f2f2ee', on: '#131517', off: '#757b81', error: '#ad1220', errorInk: '#fff1f1',
        scene: { flat: '#f7bd00', shade: '#a6aaa8', dig: '#ffc814', deep: '#a85f00', rim: '#ffdf70', key: 0.85 },
      },
    },
    cobalt: {
      name: 'Cobalt',
      dark: {
        ground: '#0b1020', ink: '#edf1fc', quiet: '#a6b1d0', accent: '#8fb0ff', soft: '#1b2443', edge: '#6f7fae', line: '#1f2948',
        main: '#5b86ff', mainInk: '#070b18', chosen: '#5b86ff', chosenInk: '#070b18', on: '#5b86ff', off: '#66749e', error: '#ff8a8a', errorInk: '#2b0606',
        pad: '#1b2443', padInk: '#edf1fc', hot: '#5b86ff', hotInk: '#070b18',
        scene: { flat: '#2b3f86', shade: '#04060d', dig: '#3a55b0', deep: '#080f2c', rim: '#93adff', key: 0.38 },
        awake: { flat: '#6d94ff', shade: '#04060d', dig: '#6a92ff', deep: '#14248a', rim: '#c3d3ff', key: 0.7 },
      },
      light: {
        ground: '#e1e9fc', ink: '#0c1740', quiet: '#414e7c', accent: '#1c44cf', soft: '#c1cfef', edge: '#5f6da0', line: '#becced',
        main: '#0c1740', mainInk: '#edf1fc', chosen: '#0c1740', chosenInk: '#edf1fc', on: '#2456f5', off: '#6b79a8', error: '#a80f2b', errorInk: '#fff1f1',
        pad: '#0c1740', padInk: '#edf1fc', hot: '#ffffff', hotInk: '#0a1233',
        scene: { flat: '#2f61ff', shade: '#a9b9e6', dig: '#2f60fb', deep: '#08186e', rim: '#9db8ff', key: 0.8 },
        awake: { flat: '#1c44cf', shade: '#a9b9e6', dig: '#1e4be0', deep: '#061253', rim: '#9db8ff', key: 0.55 },
      },
      ring: {
        ground: '#2456f5', ink: '#ffffff', quiet: '#ffffff', accent: '#ffffff', soft: '#1a45d1', edge: '#ffffff', line: '#1a45d1',
        main: '#0c1740', mainInk: '#edf1fc', chosen: '#ffffff', chosenInk: '#0a1233', on: '#ffffff', off: '#b3c4ff', error: '#0a1233', errorInk: '#ffffff',
        pad: '#0c1740', padInk: '#edf1fc', hot: '#ffffff', hotInk: '#0a1233', lit: '#ffffff', litInk: '#0a1233', idle: '#0c1740', idleInk: '#a6b1d0',
        scene: { flat: '#e9effd', shade: '#123bbd', dig: '#f1f5ff', deep: '#7690e6', rim: '#ffffff', key: 0.5 },
      },
      up: {
        ground: '#e1e9fc', ink: '#0c1740', quiet: '#414e7c', accent: '#1c44cf', soft: '#c1cfef', edge: '#5f6da0', line: '#becced',
        main: '#0c1740', mainInk: '#edf1fc', chosen: '#0c1740', chosenInk: '#edf1fc', on: '#2456f5', off: '#6b79a8', error: '#a80f2b', errorInk: '#fff1f1',
        scene: { flat: '#2f61ff', shade: '#a9b9e6', dig: '#2f60fb', deep: '#08186e', rim: '#9db8ff', key: 0.85 },
      },
    },
  };
  for (const s of Object.values(window.LOOK)) s.hunt = hunt;
})();
