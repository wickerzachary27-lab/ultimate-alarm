/* The three colour sets of "Get up". A set only fills these names, so no screen knows which one is on.
   What each name is for stands in README.md. "scene" belongs to the digits: flat and shade are for the
   version without 3D, the rest for the shader in scene.js. */
window.LOOK = {
  daybreak: {
    name: 'Daybreak',
    home: {
      ground: '#0a1824', ink: '#f3f8f6', quiet: '#9dbcc0', count: '#ffb45c', on: '#ffb45c',
      off: '#54747f', test: '#16303f', add: '#ffb45c', addInk: '#1a0f06',
      scene: { flat: '#33626d', shade: '#040c13', dig: '#3a7683', deep: '#08202e', rim: '#8cc6cf', key: 0.36 },
    },
    ring: {
      ground: '#ff9440', ink: '#0a1c28', field: '#0a1c28', fieldInk: '#fff3e2', pad: '#0f2a3a',
      padInk: '#f3f8f6', hot: '#ffb45c', hotInk: '#1a0f06', lit: '#fff6e9', litInk: '#0a1c28',
      idle: '#0f2a3a', idleInk: '#9dbcc0',
      scene: { flat: '#12384a', shade: '#c95f1b', dig: '#17475e', deep: '#03101a', rim: '#ffb67a', key: 0.9 },
    },
    up: {
      ground: '#cde6e3', ink: '#0b2530', done: '#0f2a3a', doneInk: '#f3f8f6',
      scene: { flat: '#f5792b', shade: '#8fb6b7', dig: '#ff8a30', deep: '#b83a0c', rim: '#ffb67a', key: 0.8 },
    },
  },
  graphite: {
    name: 'Graphite',
    home: {
      ground: '#131517', ink: '#f2f2ee', quiet: '#a7adb2', count: '#ffd21a', on: '#ffd21a',
      off: '#686f76', test: '#25292d', add: '#ffd21a', addInk: '#131517',
      scene: { flat: '#555b62', shade: '#070809', dig: '#666d75', deep: '#14171a', rim: '#c3cad1', key: 0.42 },
    },
    ring: {
      ground: '#ffd21a', ink: '#131517', field: '#131517', fieldInk: '#ffffff', pad: '#1b1e21',
      padInk: '#f2f2ee', hot: '#ffd21a', hotInk: '#131517', lit: '#ffffff', litInk: '#131517',
      idle: '#1b1e21', idleInk: '#a7adb2',
      scene: { flat: '#1f2326', shade: '#cfa200', dig: '#33383d', deep: '#060708', rim: '#ffe27a', key: 1 },
    },
    up: {
      ground: '#e4e6e4', ink: '#131517', done: '#131517', doneInk: '#f2f2ee',
      scene: { flat: '#f7bd00', shade: '#a6aaa8', dig: '#ffc814', deep: '#a85f00', rim: '#ffdf70', key: 0.85 },
    },
  },
  cobalt: {
    name: 'Cobalt',
    home: {
      ground: '#0b1020', ink: '#edf1fc', quiet: '#a6b1d0', count: '#8fb0ff', on: '#5b86ff',
      off: '#5a6890', test: '#19213c', add: '#5b86ff', addInk: '#070b18',
      scene: { flat: '#2b3f86', shade: '#04060d', dig: '#3a55b0', deep: '#080f2c', rim: '#93adff', key: 0.38 },
    },
    ring: {
      ground: '#2456f5', ink: '#ffffff', field: '#0a1233', fieldInk: '#ffffff', pad: '#0c1740',
      padInk: '#edf1fc', hot: '#ffffff', hotInk: '#0a1233', lit: '#ffffff', litInk: '#0a1233',
      idle: '#0c1740', idleInk: '#a6b1d0',
      scene: { flat: '#e9effd', shade: '#123bbd', dig: '#f1f5ff', deep: '#7690e6', rim: '#ffffff', key: 0.5 },
    },
    up: {
      ground: '#e1e9fc', ink: '#0c1740', done: '#0c1740', doneInk: '#edf1fc',
      scene: { flat: '#2f61ff', shade: '#a9b9e6', dig: '#2f60fb', deep: '#08186e', rim: '#9db8ff', key: 0.85 },
    },
  },
};
