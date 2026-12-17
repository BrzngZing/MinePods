#!/system/bin/sh

# The default module permission pass treats regular files as 0644. This helper
# is launched by MinePods through root and must remain executable.
set_perm "$MODPATH/system/bin/minepods-headtracker" 0 0 0755
