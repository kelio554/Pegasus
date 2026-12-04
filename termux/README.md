# Pegasus Termux CLI

The pegasus command controls the Android phone running the Pegasus app through its loopback bridge.

    mkdir -p ~/.local/bin
    cp ~/Pegasus/termux/pegasus ~/.local/bin/pegasus
    chmod +x ~/.local/bin/pegasus
    pegasus health
    pegasus pair
    pegasus status
    pegasus screen

The app must be open and its local bridge running. Enable Pegasus Accessibility and approve Android screen capture before using screen-control commands.
