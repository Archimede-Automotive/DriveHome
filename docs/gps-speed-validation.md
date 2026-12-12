# GPS speed physical validation

DriveHome displays Android's measured speed in m/s multiplied by 3.6 and rounded to the nearest km/h. It does not derive speed from position distance, extrapolate speed, or calibrate GPS to the vehicle's dashboard. The vehicle speedometer may read higher than the actual speed; disagreement alone is not proof of GPS error.

Version 0.5.24 candidate rejects cached and mock fixes for the Home speed dial, rejects future/invalid elapsed times and expires speed after 3 seconds (previously 5). A disabled current Android provider clears the fix. Known speed uncertainty above 2 m/s is rejected as before. If the receiver does not supply speed accuracy, a fresh measured speed can still be displayed: precision then is unknown. The existing 1-second request interval is not a guaranteed hardware sampling frequency. Assisted/Google provider remains opt-in.

Physical validation: compare stable indicated speeds in legal conditions at different speeds, record which source is higher, check acceleration/deceleration delay and loss of GPS, and compare with OBD read-only measured vehicle speed if available. Passenger observes or tests are documented after parking. No offsets or fake data, no additional permissions, no location history. GPS is supplementary, not a replacement for the vehicle's instruments.
