# TCP vs. UDP Measurements

Here I compare the results of UDP vs TCP on throughput and round trip time (RTT) metrics, using three pairs of machines: Rho (server) and Gee (client), Pi and Gee,
and then David Hennigan's computer to mine.  Rho, Gee and Pi reside on the Oswego CS servers, and David and I's computers were connected to a router via
ethernet. UDP measurements for throughput were done with a 2ms sleep in between message sends which was then subtracted from the total
elapsed time.

## Rho and Gee
![](Rho%20Server%20Gee%20Client%20RTT%20%28ms%29.png)

![](Rho%20Server%20Gee%20Client%20Throughput%20%28Mbps%29.png)

## Pi and Gee
![](Pi%20Server%20Gee%20Client%20RTT%20%28ms%29.png)

![](Pi%20Server%20Gee%20Client%20Throughput%20%28Mbps%29.png)

## David and I's Computers
<img src="David's Computer Server Victor's Computer Client RTT (ms).png" />
