package fr.maxlego08.koth.command.commands;

import fr.maxlego08.koth.KothPlugin;
import fr.maxlego08.koth.command.VCommand;
import fr.maxlego08.koth.zcore.enums.Message;
import fr.maxlego08.koth.zcore.enums.Permission;
import fr.maxlego08.koth.zcore.utils.commands.CommandType;

import java.util.Arrays;

public class CommandKothNow extends VCommand {

	// A day: Timer delays and the per-run override stay far from int overflow.
	private static final int MAX_MINUTES = 1440;

	public CommandKothNow(KothPlugin plugin) {
		super(plugin);
		this.setPermission(Permission.ZKOTH_NOW);
		this.addSubCommand("now");
		this.setDescription(Message.DESCRIPTION_NOW);
		this.addRequireArg("name", (a,b) -> plugin.getKothManager().getNameKoths());
		// Minutes before this run stops without a winner, instead of the koth's stopAfterSeconds.
		this.addOptionalArg("minutes", (a, b) -> Arrays.asList("15", "30", "60", "90", "120"));
	}

	@Override
	protected CommandType perform(KothPlugin plugin) {

		String name = argAsString(0);
		String given = argAsString(1);
		int minutes = given == null ? 0 : argAsInteger(1, -1);
		if (given != null && (minutes < 1 || minutes > MAX_MINUTES)) return CommandType.SYNTAX_ERROR;
		this.manager.spawnKoth(sender, name, true, minutes * 60);
		
		return CommandType.SUCCESS;
	}

}
